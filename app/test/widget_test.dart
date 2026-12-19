import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:stike_nyong/app.dart';

void main() {
  testWidgets('shows English by default', (tester) async {
    await tester.pumpWidget(const StikeNyongApp());
    await tester.pumpAndSettle();

    expect(find.text('Stike Nyong'), findsOneWidget);
    expect(find.text('Disconnected'), findsOneWidget);
  });

  testWidgets('shows Indonesian when selected', (tester) async {
    await tester.pumpWidget(const StikeNyongApp(locale: Locale('id')));
    await tester.pumpAndSettle();

    expect(find.text('Terputus'), findsOneWidget);
  });
}
