// Interactive floating 3D bull centerpiece from Stitch with drag-to-rotate and angle badge; used on LoginScreen.
import 'dart:math' as math;
import 'package:flutter/material.dart';
import '../../core/theme/app_theme.dart';

class RotatingBull extends StatefulWidget {
  const RotatingBull({super.key});

  @override
  State<RotatingBull> createState() => _RotatingBullState();
}

class _RotatingBullState extends State<RotatingBull> with SingleTickerProviderStateMixin {
  double _rotationY = 0;
  late final AnimationController _floatCtrl;

  @override
  void initState() {
    super.initState();
    _floatCtrl = AnimationController(
      vsync: this,
      duration: const Duration(seconds: 3),
    )..repeat(reverse: true);
  }

  @override
  void dispose() {
    _floatCtrl.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final degrees = ((_rotationY * 180 / math.pi) % 360).round();
    return Column(
      mainAxisSize: MainAxisSize.min,
      children: [
        GestureDetector(
          onHorizontalDragUpdate: (details) {
            setState(() {
              _rotationY += details.delta.dx * 0.015;
            });
          },
          child: AnimatedBuilder(
            animation: _floatCtrl,
            builder: (context, child) {
              final dy = math.sin(_floatCtrl.value * math.pi) * -6.0;
              return Transform.translate(offset: Offset(0, dy), child: child);
            },
            child: Container(
              width: 240,
              height: 240,
              decoration: BoxDecoration(
                shape: BoxShape.circle,
                gradient: const RadialGradient(
                  center: Alignment(0, -0.55),
                  radius: 0.9,
                  colors: [Color(0x33FFFFFF), Color(0xFF1C1B1C), Color(0xFF141314)],
                ),
                border: Border.all(color: Colors.white.withValues(alpha: 0.15)),
                boxShadow: [
                  BoxShadow(
                    color: Colors.white.withValues(alpha: 0.06),
                    blurRadius: 40,
                    spreadRadius: 2,
                  ),
                ],
              ),
              child: Transform(
                alignment: Alignment.center,
                transform: Matrix4.identity()
                  ..setEntry(3, 2, 0.0012)
                  ..rotateY(_rotationY),
                child: ClipOval(
                  child: Image.asset(
                    'assets/images/bull.png',
                    fit: BoxFit.cover,
                  ),
                ),
              ),
            ),
          ),
        ),
        const SizedBox(height: 16),
        Container(
          padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
          decoration: BoxDecoration(
            color: AppTheme.surface,
            borderRadius: BorderRadius.circular(20),
            border: Border.all(color: AppTheme.border),
          ),
          child: Row(
            mainAxisSize: MainAxisSize.min,
            children: [
              const Icon(Icons.threesixty, size: 14, color: AppTheme.textSecondary),
              const SizedBox(width: 6),
              Text(
                'Drag to rotate · $degrees°',
                style: const TextStyle(color: AppTheme.textSecondary, fontSize: 12),
              ),
            ],
          ),
        ),
      ],
    );
  }
}
