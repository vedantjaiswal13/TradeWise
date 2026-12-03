// Exact Stitch dark monochrome design tokens; applied in app.dart and all views.
import 'package:flutter/material.dart';

class AppTheme {
  AppTheme._();

  static const Color bg = Color(0xFF141314);
  static const Color outerBg = Color(0xFF0E0E0F);
  static const Color surface = Color(0xFF1C1B1C);
  static const Color card = Color(0xFF1C1B1C);
  static const Color cardHigh = Color(0xFF2A2A2A);
  static const Color border = Color(0x4047464B);
  static const Color textPrimary = Color(0xFFE5E1E2);
  static const Color textSecondary = Color(0xFFC8C5CB);
  static const Color muted = Color(0xFF929095);
  static const Color green = Color(0xFF34D399);
  static const Color greenBg = Color(0x2634D399);
  static const Color red = Color(0xFFF87171);
  static const Color redBg = Color(0x26F87171);

  static ThemeData get darkTheme {
    return ThemeData(
      brightness: Brightness.dark,
      scaffoldBackgroundColor: bg,
      colorScheme: const ColorScheme.dark(
        surface: surface,
        primary: textPrimary,
        secondary: green,
        error: red,
      ),
      cardTheme: CardThemeData(
        color: card,
        elevation: 0,
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(20),
          side: const BorderSide(color: border, width: 1),
        ),
      ),
      appBarTheme: const AppBarTheme(
        backgroundColor: bg,
        elevation: 0,
        centerTitle: true,
        foregroundColor: textPrimary,
      ),
      useMaterial3: true,
    );
  }
}
