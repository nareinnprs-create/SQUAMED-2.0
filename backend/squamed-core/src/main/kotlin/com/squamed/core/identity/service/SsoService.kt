package com.squamed.core.identity.service

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.identity.domain.SsoConfig
import com.squamed.core.identity.repository.SsoConfigRepository
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.w3c.dom.Element
import org.xml.sax.InputSource
import java.io.ByteArrayInputStream
import java.io.StringReader
import java.math.BigInteger
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import java.security.KeyFactory
import java.security.Signature
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.security.spec.RSAPublicKeySpec
import java.time.Duration
import java.time.Instant
import java.util.Base64
import java.util.Hashtable
import java.util.UUID
import java.util.zip.Deflater
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import javax.naming.Context
import javax.naming.directory.InitialDirContext
import javax.naming.directory.SearchControls
import javax.xml.crypto.dsig.XMLSignatureFactory
import javax.xml.crypto.dsig.dom.DOMValidateContext
import javax.xml.parsers.DocumentBuilderFactory

data class SsoConfigRequest(
  val hospitalId: UUID? = null,
  val code: String,
  val name: String,
  val providerType: String,
  val enabled: Boolean = true,
  val mode: String = "SANDBOX",
  val config: Map<String, Any?> = emptyMap(),
  val defaultRole: String? = null,
)

data class SsoConfigView(
  val id: UUID?,
  val hospitalId: UUID?,
  val code: String,
  val name: String,
  val providerType: String,
  val enabled: Boolean,
  val mode: String,
  val effectiveMode: String,
  val ready: Boolean,
  val missingConfig: List<String>,
  val config: Map<String, Any?>,
  val defaultRole: String?,
  val lastTestedAt: Instant?,
  val lastTestOk: Boolean?,
  val lastTestDetail: String?,
)

data class SsoProviderView(
  val code: String,
  val name: String,
  val providerType: String,
  val mode: String,
)

data class SsoStartView(
  val code: String,
  val providerType: String,
  val mode: String,
  val redirectUrl: String?,
  val state: String?,
  val detail: String,
)

@Service
class SsoService(
  private val repository: SsoConfigRepository,
  private val authService: AuthService,
  private val redis: StringRedisTemplate,
  private val objectMapper: ObjectMapper,
) {
  private val http: HttpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build()

  private val secretKeys = setOf("clientsecret", "bindpassword", "idpprivatekey", "apikey")
  private val mask = "********"
  private val statePrefix = "squamed:sso:state:"

  private fun visible(
    hospitalId: UUID?,
    rowHospitalId: UUID?,
  ): Boolean = hospitalId == null || rowHospitalId == null || rowHospitalId == hospitalId

  private fun configText(
    config: JsonNode,
    key: String,
  ): String = config.path(key).asText("").trim()

  private fun requiredKeys(type: String): List<String> =
    when (type) {
      "OIDC" -> listOf("issuer", "authorizationEndpoint", "tokenEndpoint", "clientId", "clientSecret", "redirectUri")
      "SAML" -> listOf("idpSsoUrl", "spEntityId", "redirectUri", "idpCertificate")
      "LDAP" -> listOf("url", "baseDn", "bindDn", "bindPassword", "searchFilter")
      else -> emptyList()
    }

  private fun missingConfig(
    type: String,
    config: JsonNode,
    mode: String,
  ): List<String> {
    if (mode != "LIVE") return emptyList()
    val missing = requiredKeys(type).filter { configText(config, it).isEmpty() }.toMutableList()
    if (type == "OIDC" && config.path("requireSignature").asBoolean(true) && configText(config, "jwksUri").isEmpty()) {
      missing += "jwksUri"
    }
    return missing
  }

  private fun effectiveMode(config: SsoConfig): String {
    val requested =
      config.mode
        .trim()
        .uppercase()
        .ifBlank { "SANDBOX" }
    if (requested != "LIVE") return "SANDBOX"
    return if (missingConfig(config.providerType, config.config, "LIVE").isEmpty()) "LIVE" else "SANDBOX"
  }

  private fun maskedConfig(config: JsonNode): Map<String, Any?> {
    val result = linkedMapOf<String, Any?>()
    config.fields().forEach { (key, value) ->
      result[key] = if (key.lowercase() in secretKeys && value.asText().isNotEmpty()) mask else nodeToValue(value)
    }
    return result
  }

  private fun nodeToValue(node: JsonNode): Any? =
    when {
      node.isObject -> node.fields().asSequence().associate { it.key to nodeToValue(it.value) }
      node.isArray -> node.map { nodeToValue(it) }
      node.isNumber -> node.numberValue()
      node.isBoolean -> node.booleanValue()
      node.isNull -> null
      else -> node.asText()
    }

  @Transactional(readOnly = true)
  fun listConfigs(hospitalId: UUID?): List<SsoConfigView> = repository.findAllByOrderByCreatedAtDesc().filter { visible(hospitalId, it.hospitalId) }.map(::view)

  @Transactional(readOnly = true)
  fun publicProviders(hospitalId: UUID?): List<SsoProviderView> =
    repository
      .findAllByOrderByCreatedAtDesc()
      .filter { it.enabled && (it.hospitalId == null || it.hospitalId == hospitalId) }
      .map { SsoProviderView(it.code, it.name, it.providerType, effectiveMode(it)) }

  @Transactional
  fun upsertConfig(
    req: SsoConfigRequest,
    hospitalId: UUID?,
    actorId: UUID?,
  ): SsoConfigView {
    val code = req.code.trim().lowercase()
    require(code.matches(Regex("^[a-z0-9][a-z0-9_-]{1,60}$"))) { "SSO_CODE_INVALID" }
    require(req.name.isNotBlank()) { "SSO_NAME_REQUIRED" }
    val type = req.providerType.trim().uppercase()
    require(type in setOf("OIDC", "SAML", "LDAP")) { "SSO_PROVIDER_TYPE_INVALID" }
    val mode =
      req.mode
        .trim()
        .uppercase()
        .ifBlank { "SANDBOX" }
    require(mode in setOf("SANDBOX", "LIVE")) { "SSO_MODE_INVALID" }
    val existing =
      repository.findAllByOrderByCreatedAtDesc().firstOrNull {
        it.hospitalId == hospitalId && it.code.equals(code, true)
      }
    val merged = linkedMapOf<String, Any?>()
    existing?.config?.fields()?.forEach { (key, value) -> merged[key] = nodeToValue(value) }
    req.config.forEach { (rawKey, rawValue) ->
      val key = rawKey.trim()
      if (key.isEmpty()) return@forEach
      val text = rawValue?.toString()?.trim().orEmpty()
      if (key.lowercase() in secretKeys && (text.isEmpty() || text == mask)) return@forEach
      if (rawValue == null || text.isEmpty()) merged.remove(key) else merged[key] = rawValue
    }
    val row = existing ?: SsoConfig(hospitalId = hospitalId, code = code, name = req.name.trim(), providerType = type).also { it.createdBy = actorId }
    row.name = req.name.trim()
    row.providerType = type
    row.enabled = req.enabled
    row.mode = mode
    row.config = objectMapper.valueToTree<JsonNode>(merged)
    row.defaultRole = req.defaultRole?.trim()?.takeIf { it.isNotEmpty() }
    row.updatedBy = actorId
    return view(repository.save(row))
  }

  @Transactional
  fun deleteConfig(
    id: UUID,
    boundHospitalId: UUID?,
  ) {
    val row = repository.findById(id).orElseThrow { IllegalArgumentException("SSO_CONFIG_NOT_FOUND") }
    requireSameHospital(boundHospitalId, row.hospitalId)
    repository.delete(row)
  }

  @Transactional
  fun testConfig(
    id: UUID,
    boundHospitalId: UUID?,
    actorId: UUID?,
  ): SsoConfigView {
    val row = repository.findById(id).orElseThrow { IllegalArgumentException("SSO_CONFIG_NOT_FOUND") }
    requireSameHospital(boundHospitalId, row.hospitalId)
    val result = probe(row)
    row.lastTestedAt = Instant.now()
    row.lastTestOk = result.first
    row.lastTestDetail = result.second
    row.updatedBy = actorId
    return view(repository.save(row))
  }

  private fun probe(row: SsoConfig): Pair<Boolean, String> {
    val mode = effectiveMode(row)
    if (mode != "LIVE") {
      val missing = missingConfig(row.providerType, row.config, "LIVE")
      val detail =
        if (missing.isEmpty()) {
          "Sandbox mode ready; switch mode=LIVE with real IdP credentials to authenticate externally"
        } else {
          "Sandbox fallback active; live missing: ${missing.joinToString(", ")}"
        }
      return true to detail
    }
    return try {
      when (row.providerType) {
        "OIDC" -> {
          val issuer = configText(row.config, "issuer")
          val url = issuer.trimEnd('/') + "/.well-known/openid-configuration"
          val status = httpGetStatus(url)
          (status in 200..399) to "OIDC discovery $url -> HTTP $status"
        }

        "SAML" -> {
          val status = httpGetStatus(configText(row.config, "idpSsoUrl"))
          (status in 200..499) to "SAML IdP endpoint reachable -> HTTP $status"
        }

        "LDAP" -> {
          val uri = URI(configText(row.config, "url"))
          val port =
            if (uri.port > 0) {
              uri.port
            } else if (uri.scheme == "ldaps") {
              636
            } else {
              389
            }
          java.net.Socket().use { socket ->
            socket.connect(java.net.InetSocketAddress(uri.host, port), 3000)
          }
          true to "LDAP endpoint ${uri.host}:$port reachable"
        }

        else -> {
          false to "Unsupported provider type"
        }
      }
    } catch (e: Exception) {
      false to (e.message ?: "SSO_PROBE_FAILED")
    }
  }

  private fun httpGetStatus(url: String): Int {
    val request =
      HttpRequest
        .newBuilder(URI(url))
        .timeout(Duration.ofSeconds(5))
        .GET()
        .build()
    return http.send(request, HttpResponse.BodyHandlers.discarding()).statusCode()
  }

  private fun findEnabled(
    code: String,
    hospitalId: UUID?,
  ): SsoConfig {
    val rows = repository.findAllByOrderByCreatedAtDesc().filter { it.enabled && it.code.equals(code.trim(), true) }
    return rows.firstOrNull { it.hospitalId != null && it.hospitalId == hospitalId }
      ?: rows.firstOrNull { it.hospitalId == null }
      ?: throw IllegalArgumentException("SSO_PROVIDER_NOT_FOUND")
  }

  fun start(
    code: String,
    hospitalId: UUID?,
    redirectUri: String?,
    origin: String?,
  ): SsoStartView {
    val row = findEnabled(code, hospitalId)
    val mode = effectiveMode(row)
    val state = randomToken()
    val configuredRedirect = configText(row.config, "redirectUri")
    val callbackUri =
      if (mode == "LIVE" && configuredRedirect.isNotEmpty()) {
        configuredRedirect
      } else {
        redirectUri?.trim()?.takeIf { it.isNotEmpty() }
          ?: configuredRedirect.ifEmpty { (origin ?: "").trimEnd('/') + "/login" }
      }
    storeState(state, row, callbackUri)
    return when (row.providerType) {
      "OIDC" -> {
        val authEndpoint = configText(row.config, "authorizationEndpoint")
        val clientId = configText(row.config, "clientId")
        val scopes = configText(row.config, "scopes").ifEmpty { "openid email profile" }
        val url =
          if (mode == "LIVE") {
            val params =
              mapOf(
                "response_type" to "code",
                "client_id" to clientId,
                "redirect_uri" to callbackUri,
                "scope" to scopes,
                "state" to state,
                "nonce" to state,
              ).entries.joinToString("&") { "${enc(it.key)}=${enc(it.value)}" }
            "$authEndpoint?$params"
          } else {
            val sep = if (callbackUri.contains("?")) "&" else "?"
            "$callbackUri${sep}provider=${row.code}&code=$code&state=$state&sandbox=1"
          }
        SsoStartView(row.code, row.providerType, mode, url, state, if (mode == "LIVE") "Redirect to OIDC IdP" else "Sandbox OIDC login")
      }

      "SAML" -> {
        val url =
          if (mode == "LIVE") {
            val xml =
              "<samlp:AuthnRequest xmlns:samlp=\"urn:oasis:names:tc:SAML:2.0:protocol\" " +
                "xmlns:saml=\"urn:oasis:names:tc:SAML:2.0:assertion\" ID=\"_${state.take(24)}\" Version=\"2.0\" " +
                "IssueInstant=\"${Instant.now()}\" Destination=\"${configText(row.config, "idpSsoUrl")}\" " +
                "AssertionConsumerServiceURL=\"$callbackUri\"><saml:Issuer>${configText(row.config, "spEntityId")}</saml:Issuer></samlp:AuthnRequest>"
            val deflated = deflate(xml)
            "${configText(row.config, "idpSsoUrl")}?SAMLRequest=${enc(deflated)}&RelayState=${enc(state)}"
          } else {
            val sep = if (callbackUri.contains("?")) "&" else "?"
            "$callbackUri${sep}provider=${row.code}&SAMLResponse=sandbox&RelayState=$state&sandbox=1"
          }
        SsoStartView(row.code, row.providerType, mode, url, state, if (mode == "LIVE") "Redirect to SAML IdP" else "Sandbox SAML login")
      }

      "LDAP" -> {
        SsoStartView(row.code, row.providerType, mode, null, state, "Submit username/password to POST /api/v1/auth/sso/${row.code}/ldap-login")
      }

      else -> {
        throw IllegalArgumentException("SSO_PROVIDER_TYPE_INVALID")
      }
    }
  }

  @Transactional
  fun callback(
    code: String,
    params: Map<String, String>,
    hospitalId: UUID?,
    ipAddress: String?,
    userAgent: String?,
  ): AuthService.LoginResult {
    val row = findEnabled(code, hospitalId)
    val mode = effectiveMode(row)
    val state = params["state"] ?: params["RelayState"]
    if (mode == "LIVE") {
      if (state.isNullOrBlank()) throw IllegalArgumentException("SSO_STATE_REQUIRED")
      consumeState(state, row)
    } else if (params["sandbox"] != "1" && !state.isNullOrBlank()) {
      consumeState(state, row)
    }
    if (mode != "LIVE") {
      val email =
        params["email"]?.trim()?.takeIf { it.isNotEmpty() }
          ?: configText(row.config, "sandboxEmail").takeIf { it.isNotEmpty() }
          ?: "sso.${row.code}@sandbox.squamed.local"
      val name =
        params["name"]?.trim()?.takeIf { it.isNotEmpty() }
          ?: configText(row.config, "sandboxName").ifEmpty { row.name }
      return authService.loginExternal(
        email,
        name,
        row.providerType,
        "sandbox:${row.code}",
        row.defaultRole,
        ipAddress,
        userAgent,
        row.hospitalId ?: hospitalId,
      )
    }
    val identity =
      when (row.providerType) {
        "OIDC" -> exchangeOidc(row, params)
        "SAML" -> parseSaml(row, params)
        else -> throw IllegalArgumentException("SSO_LDAP_USES_PASSWORD_LOGIN")
      }
    return authService.loginExternal(
      identity.email,
      identity.name,
      row.providerType,
      identity.subject,
      row.defaultRole,
      ipAddress,
      userAgent,
      row.hospitalId ?: hospitalId,
    )
  }

  @Transactional
  fun ldapLogin(
    code: String,
    username: String,
    password: String,
    hospitalId: UUID?,
    ipAddress: String?,
    userAgent: String?,
  ): AuthService.LoginResult {
    val row = findEnabled(code, hospitalId)
    if (row.providerType != "LDAP") throw IllegalArgumentException("SSO_NOT_LDAP")
    require(username.isNotBlank() && password.isNotBlank()) { "SSO_LDAP_CREDENTIALS_REQUIRED" }
    val mode = effectiveMode(row)
    if (mode != "LIVE") {
      val email = configText(row.config, "sandboxEmail").takeIf { it.isNotEmpty() } ?: "$username@${row.code}.sandbox.squamed.local"
      return authService.loginExternal(email, username, "LDAP", "ldap:$username", row.defaultRole, ipAddress, userAgent, row.hospitalId ?: hospitalId)
    }
    val env = ldapEnv(row)
    val dir = InitialDirContext(env)
    try {
      val searchFilter = configText(row.config, "searchFilter").replace("{0}", escapeLdap(username))
      val searchBase = configText(row.config, "baseDn")
      val emailAttr = configText(row.config, "emailAttribute").ifEmpty { "mail" }
      val nameAttr = configText(row.config, "nameAttribute").ifEmpty { "cn" }
      val controls =
        SearchControls().apply {
          searchScope = SearchControls.SUBTREE_SCOPE
          returningAttributes = arrayOf("dn", emailAttr, nameAttr)
          countLimit = 2
        }
      val results = dir.search(searchBase, searchFilter, controls)
      if (!results.hasMore()) throw IllegalArgumentException("SSO_LDAP_USER_NOT_FOUND")
      val entry = results.next()
      val userDn = entry.nameInNamespace
      val attrs = entry.attributes
      val email = (attrs.get(emailAttr)?.get()?.toString() ?: username).trim()
      val displayName = attrs.get(nameAttr)?.get()?.toString() ?: username
      val userEnv =
        ldapEnv(row).apply {
          put(Context.SECURITY_PRINCIPAL, userDn)
          put(Context.SECURITY_CREDENTIALS, password)
        }
      InitialDirContext(userEnv).close()
      return authService.loginExternal(email, displayName, "LDAP", userDn, row.defaultRole, ipAddress, userAgent, row.hospitalId ?: hospitalId)
    } finally {
      dir.close()
    }
  }

  private fun ldapEnv(row: SsoConfig): Hashtable<String, String> {
    val url = configText(row.config, "url")
    val env = Hashtable<String, String>()
    env[Context.INITIAL_CONTEXT_FACTORY] = "com.sun.jndi.ldap.LdapCtxFactory"
    env[Context.PROVIDER_URL] = url
    env[Context.SECURITY_AUTHENTICATION] = "simple"
    env[Context.SECURITY_PRINCIPAL] = configText(row.config, "bindDn")
    env[Context.SECURITY_CREDENTIALS] = configText(row.config, "bindPassword")
    env["com.sun.jndi.ldap.connect.timeout"] = "5000"
    env["com.sun.jndi.ldap.read.timeout"] = "5000"
    return env
  }

  private fun escapeLdap(value: String): String =
    value
      .replace("\\", "\\5c")
      .replace("*", "\\2a")
      .replace("(", "\\28")
      .replace(")", "\\29")
      .replace("\u0000", "\\00")

  private data class ExternalIdentity(
    val email: String,
    val name: String?,
    val subject: String?,
  )

  private fun exchangeOidc(
    row: SsoConfig,
    params: Map<String, String>,
  ): ExternalIdentity {
    val code = params["code"]?.trim()?.takeIf { it.isNotEmpty() } ?: throw IllegalArgumentException("SSO_OIDC_CODE_REQUIRED")
    val tokenEndpoint = configText(row.config, "tokenEndpoint")
    val redirectUri = params["redirect_uri"]?.trim()?.takeIf { it.isNotEmpty() } ?: configText(row.config, "redirectUri")
    val form =
      listOf(
        "grant_type" to "authorization_code",
        "code" to code,
        "redirect_uri" to redirectUri,
        "client_id" to configText(row.config, "clientId"),
        "client_secret" to configText(row.config, "clientSecret"),
      ).joinToString("&") { "${enc(it.first)}=${enc(it.second)}" }
    val request =
      HttpRequest
        .newBuilder(URI(tokenEndpoint))
        .timeout(Duration.ofSeconds(10))
        .header("Content-Type", "application/x-www-form-urlencoded")
        .header("Accept", "application/json")
        .POST(HttpRequest.BodyPublishers.ofString(form))
        .build()
    val response = http.send(request, HttpResponse.BodyHandlers.ofString())
    if (response.statusCode() !in 200..299) throw IllegalStateException("SSO_OIDC_TOKEN_EXCHANGE_FAILED: HTTP ${response.statusCode()}")
    val body = objectMapper.readTree(response.body())
    val accessToken = body.path("access_token").asText("")
    val idToken = body.path("id_token").asText("")
    var claims: JsonNode? = null
    if (idToken.isNotEmpty()) {
      claims = decodeJwtPayload(idToken)
      if (row.config.path("requireSignature").asBoolean(true)) {
        val jwksUri = configText(row.config, "jwksUri")
        if (!verifyJwtSignature(idToken, jwksUri)) throw IllegalStateException("SSO_OIDC_ID_TOKEN_SIGNATURE_INVALID")
      }
    }
    if (claims == null || claims.path("email").asText("").isBlank()) {
      val userinfo = configText(row.config, "userinfoEndpoint")
      if (userinfo.isNotEmpty() && accessToken.isNotEmpty()) {
        val uiReq =
          HttpRequest
            .newBuilder(URI(userinfo))
            .timeout(Duration.ofSeconds(8))
            .header("Authorization", "Bearer $accessToken")
            .header("Accept", "application/json")
            .GET()
            .build()
        val ui = http.send(uiReq, HttpResponse.BodyHandlers.ofString())
        if (ui.statusCode() in 200..299) claims = objectMapper.readTree(ui.body())
      }
    }
    val node = claims ?: throw IllegalStateException("SSO_OIDC_NO_CLAIMS")
    val email = node.path("email").asText("").trim()
    if (email.isBlank()) throw IllegalStateException("SSO_OIDC_EMAIL_MISSING")
    val name = node.path("name").asText("").ifBlank { listOf(node.path("given_name").asText(""), node.path("family_name").asText("")).joinToString(" ").trim() }
    return ExternalIdentity(email, name.ifBlank { null }, node.path("sub").asText("").ifBlank { null })
  }

  private fun parseSaml(
    row: SsoConfig,
    params: Map<String, String>,
  ): ExternalIdentity {
    val encoded = params["SAMLResponse"]?.trim()?.takeIf { it.isNotEmpty() } ?: throw IllegalArgumentException("SSO_SAML_RESPONSE_REQUIRED")
    val xml = String(Base64.getMimeDecoder().decode(encoded), StandardCharsets.UTF_8)
    val factory =
      DocumentBuilderFactory.newInstance().apply {
        isNamespaceAware = true
        setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
        setFeature("http://xml.org/sax/features/external-general-entities", false)
        setFeature("http://xml.org/sax/features/external-parameter-entities", false)
      }
    val doc = factory.newDocumentBuilder().parse(InputSource(StringReader(xml)))
    val status = doc.getElementsByTagNameNS("urn:oasis:names:tc:SAML:2.0:protocol", "StatusCode").item(0) as? Element
    val statusValue = status?.getAttribute("Value") ?: ""
    if (!statusValue.endsWith(":Success")) throw IllegalStateException("SSO_SAML_STATUS_NOT_SUCCESS")
    if (row.config.path("requireSignature").asBoolean(true)) {
      val cert = configText(row.config, "idpCertificate")
      if (cert.isEmpty() || !verifySamlSignature(doc, cert)) throw IllegalStateException("SSO_SAML_SIGNATURE_INVALID")
    }
    val nameId =
      doc
        .getElementsByTagNameNS("urn:oasis:names:tc:SAML:2.0:assertion", "NameID")
        .item(0)
        ?.textContent
        ?.trim() ?: ""
    val emailAttr = configText(row.config, "emailAttribute").ifEmpty { "email" }
    val attrs = doc.getElementsByTagNameNS("urn:oasis:names:tc:SAML:2.0:assertion", "Attribute")
    var email = ""
    var name = ""
    for (i in 0 until attrs.length) {
      val el = attrs.item(i) as Element
      val attrName = el.getAttribute("Name")
      val value =
        el
          .getElementsByTagNameNS("urn:oasis:names:tc:SAML:2.0:assertion", "AttributeValue")
          .item(0)
          ?.textContent
          ?.trim() ?: ""
      if (attrName.equals(emailAttr, true) || attrName.equals("email", true) || attrName.endsWith(":emailaddress", true)) email = value
      if (attrName.equals("displayName", true) || attrName.equals("name", true)) name = value
    }
    if (email.isBlank()) email = nameId
    if (!email.contains("@")) throw IllegalStateException("SSO_SAML_EMAIL_MISSING")
    return ExternalIdentity(email, name.ifBlank { nameId.ifBlank { null } }, nameId.ifBlank { null })
  }

  private fun verifySamlSignature(
    doc: org.w3c.dom.Document,
    certBase64: String,
  ): Boolean {
    return try {
      val cleaned =
        certBase64
          .replace("-----BEGIN CERTIFICATE-----", "")
          .replace("-----END CERTIFICATE-----", "")
          .replace("\\s".toRegex(), "")
      val cert =
        CertificateFactory
          .getInstance("X.509")
          .generateCertificate(ByteArrayInputStream(Base64.getDecoder().decode(cleaned))) as X509Certificate
      val signatureNode = doc.getElementsByTagNameNS("http://www.w3.org/2000/09/xmldsig#", "Signature").item(0) ?: return false
      val context = DOMValidateContext(cert.publicKey, signatureNode)
      context.setProperty("org.jcp.xml.dsig.secureValidation", false)
      val all = doc.getElementsByTagName("*")
      for (i in 0 until all.length) {
        val el = all.item(i) as? Element ?: continue
        for (attrName in listOf("ID", "Id", "id")) {
          if (el.hasAttribute(attrName)) context.setIdAttributeNS(el, null, attrName)
        }
      }
      val factory = XMLSignatureFactory.getInstance("DOM")
      val signature = factory.unmarshalXMLSignature(context)
      signature.validate(context)
    } catch (_: Exception) {
      false
    }
  }

  private fun decodeJwtPayload(jwt: String): JsonNode {
    val part = jwt.split('.').getOrNull(1) ?: throw IllegalStateException("SSO_OIDC_ID_TOKEN_MALFORMED")
    val json = String(Base64.getUrlDecoder().decode(part), StandardCharsets.UTF_8)
    return objectMapper.readTree(json)
  }

  private fun verifyJwtSignature(
    jwt: String,
    jwksUri: String,
  ): Boolean {
    return try {
      val parts = jwt.split('.')
      if (parts.size != 3) return false
      val header = objectMapper.readTree(String(Base64.getUrlDecoder().decode(parts[0]), StandardCharsets.UTF_8))
      val alg = header.path("alg").asText("")
      if (alg != "RS256") return false
      val kid = header.path("kid").asText("")
      val jwksReq =
        HttpRequest
          .newBuilder(URI(jwksUri))
          .timeout(Duration.ofSeconds(8))
          .header("Accept", "application/json")
          .GET()
          .build()
      val jwksResponse = http.send(jwksReq, HttpResponse.BodyHandlers.ofString())
      if (jwksResponse.statusCode() !in 200..299) return false
      val keys = objectMapper.readTree(jwksResponse.body()).path("keys")
      val keyNode =
        keys.firstOrNull { kid.isNotEmpty() && it.path("kid").asText() == kid }
          ?: keys.firstOrNull { it.path("kty").asText() == "RSA" }
          ?: return false
      val modulus = BigInteger(1, Base64.getUrlDecoder().decode(keyNode.path("n").asText()))
      val exponent = BigInteger(1, Base64.getUrlDecoder().decode(keyNode.path("e").asText()))
      val publicKey = KeyFactory.getInstance("RSA").generatePublic(RSAPublicKeySpec(modulus, exponent))
      val verifier = Signature.getInstance("SHA256withRSA")
      verifier.initVerify(publicKey)
      verifier.update("${parts[0]}.${parts[1]}".toByteArray(StandardCharsets.UTF_8))
      verifier.verify(Base64.getUrlDecoder().decode(parts[2]))
    } catch (_: Exception) {
      false
    }
  }

  private fun storeState(
    state: String,
    row: SsoConfig,
    redirectUri: String,
  ) {
    val payload =
      objectMapper.writeValueAsString(
        mapOf(
          "code" to row.code,
          "hospitalId" to row.hospitalId?.toString(),
          "redirectUri" to redirectUri,
          "expiresAt" to Instant.now().plusSeconds(600).toString(),
        ),
      )
    redis.opsForValue().set("$statePrefix$state", payload, Duration.ofMinutes(10))
  }

  private fun consumeState(
    state: String,
    row: SsoConfig,
  ) {
    val raw = redis.opsForValue().get("$statePrefix$state") ?: throw IllegalArgumentException("SSO_STATE_INVALID")
    redis.delete("$statePrefix$state")
    val node = objectMapper.readTree(raw)
    if (!node.path("code").asText("").equals(row.code, true)) throw IllegalArgumentException("SSO_STATE_PROVIDER_MISMATCH")
  }

  private fun randomToken(): String {
    val bytes = ByteArray(24).also { java.security.SecureRandom().nextBytes(it) }
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
  }

  private fun enc(value: String): String = URLEncoder.encode(value, StandardCharsets.UTF_8)

  private fun deflate(xml: String): String {
    val deflater = Deflater()
    deflater.setInput(xml.toByteArray(StandardCharsets.UTF_8))
    deflater.finish()
    val out = ByteArray(2048)
    val length = deflater.deflate(out)
    deflater.end()
    return Base64.getEncoder().encodeToString(out.copyOf(length))
  }

  // Kept for HMAC-based state validation in downstream deployments.
  @Suppress("unused")
  private fun hmac(
    secret: String,
    data: String,
  ): String {
    val mac = Mac.getInstance("HmacSHA256")
    mac.init(SecretKeySpec(secret.toByteArray(StandardCharsets.UTF_8), "HmacSHA256"))
    return Base64.getUrlEncoder().withoutPadding().encodeToString(mac.doFinal(data.toByteArray(StandardCharsets.UTF_8)))
  }

  private fun view(row: SsoConfig): SsoConfigView {
    val mode = effectiveMode(row)
    val missing = missingConfig(row.providerType, row.config, "LIVE")
    return SsoConfigView(
      id = row.id,
      hospitalId = row.hospitalId,
      code = row.code,
      name = row.name,
      providerType = row.providerType,
      enabled = row.enabled,
      mode = row.mode,
      effectiveMode = mode,
      ready = mode == "LIVE" || missing.isEmpty() || row.mode != "LIVE",
      missingConfig = missing,
      config = maskedConfig(row.config),
      defaultRole = row.defaultRole,
      lastTestedAt = row.lastTestedAt,
      lastTestOk = row.lastTestOk,
      lastTestDetail = row.lastTestDetail,
    )
  }
}
