import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:go_router/go_router.dart';

import '../../../../core/constants/app_colors.dart';
import '../../../../core/localization/app_strings.dart';
import '../../../../core/network/api_client.dart';
import '../../../../core/utils/formatters.dart';
import '../../../../core/widgets/app_card.dart';

class TrackSearchScreen extends StatefulWidget {
  const TrackSearchScreen({super.key});

  @override
  State<TrackSearchScreen> createState() => _TrackSearchScreenState();
}

class _TrackSearchScreenState extends State<TrackSearchScreen> {
  final TextEditingController _referenceController = TextEditingController();
  final ApiClient _api = ApiClient();

  bool _loading = false;
  bool _notFound = false;
  ApiException? _error;
  String? _localErrorKey;

  @override
  void dispose() {
    _referenceController.dispose();
    _api.close();
    super.dispose();
  }

  void _setReference(String value) {
    final cleaned = normalizeReferenceInput(value);
    _referenceController.value = TextEditingValue(
      text: cleaned,
      selection: TextSelection.collapsed(offset: cleaned.length),
    );
  }

  Future<void> _paste() async {
    final s = context.sRead;
    final data = await Clipboard.getData('text/plain');
    if (!mounted) return;
    final text = data?.text ?? '';
    if (text.trim().isEmpty) {
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text(s.t('track.clipboardEmpty'))),
      );
      return;
    }
    _setReference(text);
    setState(() {
      _localErrorKey = null;
      _notFound = false;
      _error = null;
    });
  }

  Future<void> _search() async {
    final reference = normalizeReferenceInput(_referenceController.text);
    _setReference(reference);

    if (!isValidReferenceFormat(reference)) {
      setState(() {
        _localErrorKey = 'track.invalidReference';
        _notFound = false;
        _error = null;
      });
      return;
    }

    FocusScope.of(context).unfocus();
    setState(() {
      _loading = true;
      _localErrorKey = null;
      _notFound = false;
      _error = null;
    });

    try {
      final snapshot = await _api.locateTransaction(reference);
      if (!mounted) return;
      setState(() => _loading = false);
      final flowParam =
          snapshot.isCryptoToMobileMoney ? 'c2m' : 'm2c';
      context.push(
        '/track/${Uri.encodeComponent(reference)}?flow=$flowParam',
        extra: snapshot,
      );
    } on ApiException catch (e) {
      if (!mounted) return;
      setState(() {
        _loading = false;
        if (e.statusCode == 404) {
          _notFound = true;
        } else {
          _error = e;
        }
      });
    }
  }

  String? _errorMessage(AppStrings s) {
    if (_localErrorKey != null) return s.t(_localErrorKey!);
    if (_notFound) return s.t('track.notFound');
    if (_error != null) return _error!.friendlyMessage(s);
    return null;
  }

  @override
  Widget build(BuildContext context) {
    final s = context.s;
    final errorMessage = _errorMessage(s);

    return Scaffold(
      appBar: AppBar(
        backgroundColor: AppColors.background,
        surfaceTintColor: Colors.transparent,
        title: Text(
          s.t('track.searchTitle'),
          style: const TextStyle(
            color: AppColors.textPrimary,
            fontSize: 18,
            fontWeight: FontWeight.w700,
          ),
        ),
      ),
      body: SafeArea(
        child: SingleChildScrollView(
          padding: const EdgeInsets.fromLTRB(20, 12, 20, 28),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(
                s.t('track.searchSubtitle'),
                style: const TextStyle(
                  color: AppColors.textSecondary,
                  fontSize: 13,
                  height: 1.45,
                ),
              ),
              const SizedBox(height: 20),
              AppCard(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      s.t('track.referenceLabel'),
                      style: const TextStyle(
                        color: AppColors.textSecondary,
                        fontSize: 13,
                        fontWeight: FontWeight.w600,
                      ),
                    ),
                    const SizedBox(height: 8),
                    Row(
                      children: [
                        Expanded(
                          child: Container(
                            decoration: BoxDecoration(
                              color: AppColors.background,
                              borderRadius: BorderRadius.circular(12),
                              border: Border.all(color: AppColors.border),
                            ),
                            child: TextField(
                              controller: _referenceController,
                              textCapitalization: TextCapitalization.characters,
                              autocorrect: false,
                              enableSuggestions: false,
                              keyboardType: TextInputType.text,
                              textInputAction: TextInputAction.search,
                              style: const TextStyle(
                                fontSize: 15,
                                fontWeight: FontWeight.w700,
                                letterSpacing: 0.8,
                                color: AppColors.textPrimary,
                              ),
                              inputFormatters: [
                                TextInputFormatter.withFunction(
                                  (oldValue, newValue) {
                                    final cleaned = normalizeReferenceInput(
                                      newValue.text,
                                    );
                                    return newValue.copyWith(
                                      text: cleaned,
                                      selection: TextSelection.collapsed(
                                        offset: cleaned.length,
                                      ),
                                    );
                                  },
                                ),
                                LengthLimitingTextInputFormatter(20),
                              ],
                              decoration: InputDecoration(
                                border: InputBorder.none,
                                isDense: true,
                                contentPadding: const EdgeInsets.symmetric(
                                  horizontal: 14,
                                  vertical: 14,
                                ),
                                hintText: s.t('track.referenceHint'),
                              ),
                              onSubmitted: (_) => _search(),
                            ),
                          ),
                        ),
                        const SizedBox(width: 8),
                        OutlinedButton.icon(
                          onPressed: _loading ? null : _paste,
                          icon: const Icon(Icons.paste_rounded, size: 18),
                          label: Text(s.t('track.paste')),
                          style: OutlinedButton.styleFrom(
                            foregroundColor: AppColors.primary,
                            side: const BorderSide(color: AppColors.border),
                            padding: const EdgeInsets.symmetric(
                              horizontal: 12,
                              vertical: 14,
                            ),
                            shape: RoundedRectangleBorder(
                              borderRadius: BorderRadius.circular(12),
                            ),
                          ),
                        ),
                      ],
                    ),
                    const SizedBox(height: 14),
                    SizedBox(
                      width: double.infinity,
                      height: 50,
                      child: ElevatedButton.icon(
                        onPressed: _loading ? null : _search,
                        icon: _loading
                            ? const SizedBox(
                                width: 18,
                                height: 18,
                                child: CircularProgressIndicator(
                                  strokeWidth: 2,
                                  color: Colors.white,
                                ),
                              )
                            : const Icon(Icons.search_rounded),
                        label: Text(
                          _loading
                              ? s.t('track.searching')
                              : s.t('track.search'),
                          style: const TextStyle(
                            fontSize: 15,
                            fontWeight: FontWeight.w700,
                          ),
                        ),
                        style: ElevatedButton.styleFrom(
                          backgroundColor: AppColors.primary,
                          foregroundColor: Colors.white,
                          disabledBackgroundColor: AppColors.primary
                              .withValues(alpha: 0.6),
                          shape: RoundedRectangleBorder(
                            borderRadius: BorderRadius.circular(12),
                          ),
                        ),
                      ),
                    ),
                  ],
                ),
              ),
              if (errorMessage != null) ...[
                const SizedBox(height: 16),
                AppCard(
                  borderColor: Colors.red.shade200,
                  color: const Color(0xFFFFF5F5),
                  child: Row(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      const Icon(
                        Icons.error_outline,
                        color: Colors.red,
                        size: 20,
                      ),
                      const SizedBox(width: 10),
                      Expanded(
                        child: Text(
                          errorMessage,
                          style: const TextStyle(
                            color: Colors.red,
                            fontSize: 13,
                            fontWeight: FontWeight.w600,
                            height: 1.4,
                          ),
                        ),
                      ),
                    ],
                  ),
                ),
              ],
            ],
          ),
        ),
      ),
    );
  }
}
