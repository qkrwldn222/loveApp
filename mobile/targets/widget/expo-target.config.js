/** @type {import('@bacons/apple-targets/app.plugin').ConfigFunction} */
module.exports = (config) => ({
  type: 'widget',
  name: 'DdayWidget',
  displayName: '우리 D-day',
  deploymentTarget: '17.0',
  colors: {
    // 따뜻한 기록 테마 primary (스펙 34장) — 위젯 편집 tint
    $accent: '#B95E5E',
    $widgetBackground: { color: '#FFF9F2', darkColor: '#171B26' },
  },
  entitlements: {
    'com.apple.security.application-groups':
      config.ios.entitlements['com.apple.security.application-groups'],
  },
});
