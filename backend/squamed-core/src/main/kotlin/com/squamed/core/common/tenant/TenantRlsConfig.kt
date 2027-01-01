package com.squamed.core.common.tenant

import org.springframework.beans.factory.config.BeanPostProcessor
import org.springframework.stereotype.Component
import javax.sql.DataSource

@Component
class TenantAwareDataSourcePostProcessor : BeanPostProcessor {
  override fun postProcessAfterInitialization(
    bean: Any,
    beanName: String,
  ): Any =
    if (beanName == "dataSource" && bean is DataSource && bean !is TenantAwareDataSource) {
      TenantAwareDataSource(bean)
    } else {
      bean
    }
}
