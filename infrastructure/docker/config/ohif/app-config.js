// 02.09: OHIF viewer config. The viewer talks DICOMweb to Orthanc, which is the only place studies
// live in the dev stack. `qidoRoot`/`wadoRoot` are the host-visible Orthanc DICOMweb paths.
window.config = {
  routerBasename: '/',
  showStudyList: true,
  servers: {
    dicomWeb: [
      {
        name: 'SQUAMED Orthanc',
        wadoUriRoot: 'http://localhost:8042/dicom-web',
        qidoRoot: 'http://localhost:8042/dicom-web',
        wadoRoot: 'http://localhost:8042/dicom-web',
        qidoSupportsIncludeField: true,
        imageRendering: 'wadors',
        thumbnailRendering: 'wadors',
        enableStudyLazyLoad: true,
        supportsFuzzyMatching: false,
        supportsWildcard: true,
      },
    ],
  },
  defaultDataSourceName: 'dicomWeb',
  hotkeys: [],
};
