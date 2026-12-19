import 'package:flutter/foundation.dart';
import 'package:flutter/widgets.dart';

/// All user-facing text lives here, per language.
/// English ('en') is the default and the fallback for missing keys.
class AppStrings {
  const AppStrings(this.locale);

  final Locale locale;

  static const defaultLocale = Locale('en');
  static const supportedLocales = [Locale('en'), Locale('id')];
  static const delegate = _AppStringsDelegate();

  static const _values = <String, Map<String, String>>{
    'en': {
      'appName': 'Stike Nyong',
      'statusDisconnected': 'Disconnected',
      'setupReady': 'Project ready. Controls are coming next.',
    },
    'id': {
      'appName': 'Stike Nyong',
      'statusDisconnected': 'Terputus',
      'setupReady': 'Proyek siap. Kontrol menyusul.',
    },
  };

  static AppStrings of(BuildContext context) =>
      Localizations.of<AppStrings>(context, AppStrings)!;

  String _t(String key) =>
      _values[locale.languageCode]?[key] ?? _values['en']![key]!;

  String get appName => _t('appName');
  String get statusDisconnected => _t('statusDisconnected');
  String get setupReady => _t('setupReady');
}

class _AppStringsDelegate extends LocalizationsDelegate<AppStrings> {
  const _AppStringsDelegate();

  @override
  bool isSupported(Locale locale) => AppStrings.supportedLocales
      .any((l) => l.languageCode == locale.languageCode);

  @override
  Future<AppStrings> load(Locale locale) =>
      SynchronousFuture(AppStrings(locale));

  @override
  bool shouldReload(_AppStringsDelegate old) => false;
}
