import 'package:flutter/material.dart';
import 'package:carousel_slider/carousel_slider.dart';
import '../../../../core/constants/app_colors.dart';

class AdCarousel extends StatelessWidget {
  const AdCarousel({super.key});

  // Placeholders en attendant les visuels réels / une source de données.
  static const List<_AdSlide> _slides = [
    _AdSlide(title: 'Transferts instantanés', color: AppColors.primary),
    _AdSlide(title: 'Taux compétitifs USDT', color: AppColors.accent),
  ];

  @override
  Widget build(BuildContext context) {
    return CarouselSlider(
      options: CarouselOptions(
        height: 130,
        viewportFraction: 0.9,
        autoPlay: true,
        autoPlayInterval: const Duration(seconds: 5),
        enlargeCenterPage: true,
      ),
      items: _slides.map((slide) {
        return Container(
          margin: const EdgeInsets.symmetric(horizontal: 6),
          decoration: BoxDecoration(
            color: slide.color,
            borderRadius: BorderRadius.circular(18),
          ),
          alignment: Alignment.centerLeft,
          padding: const EdgeInsets.all(20),
          child: Text(
            slide.title,
            style: const TextStyle(
              color: Colors.white,
              fontSize: 16,
              fontWeight: FontWeight.w700,
            ),
          ),
        );
      }).toList(),
    );
  }
}

class _AdSlide {
  final String title;
  final Color color;
  const _AdSlide({required this.title, required this.color});
}