import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../core/theme/mate_colors.dart';
import '../../../shared/widgets/ambient_green.dart';
import '../data/profile_repository.dart';
import 'profile_providers.dart';
import 'widgets/profile_scaffold.dart';

class AccountScreen extends ConsumerStatefulWidget {
  const AccountScreen({super.key});

  @override
  ConsumerState<AccountScreen> createState() => _AccountScreenState();
}

class _AccountScreenState extends ConsumerState<AccountScreen> {
  static const String nameHint = 'Adicione seu nome';
  static const String saveErrorMessage =
      'Não foi possível salvar. Tente novamente.';

  final TextEditingController _nameController = TextEditingController();

  bool _initialized = false;
  bool _isSaving = false;
  String? _errorMessage;
  String _savedName = '';

  @override
  void dispose() {
    _nameController.dispose();
    super.dispose();
  }

  void _initializeFrom(String name) {
    if (_initialized) {
      return;
    }
    _initialized = true;
    _savedName = name;
    _nameController.text = name;
  }

  bool get _hasChanges => _nameController.text.trim() != _savedName.trim();

  bool get _canSave =>
      !_isSaving && _hasChanges && _nameController.text.trim().isNotEmpty;

  Future<void> _save() async {
    final String trimmedName = _nameController.text.trim();
    if (trimmedName.isEmpty) {
      return;
    }
    setState(() {
      _isSaving = true;
      _errorMessage = null;
    });
    try {
      await ref.read(profileRepositoryProvider).updateName(trimmedName);
      ref.invalidate(userProfileProvider);
      if (!mounted) {
        return;
      }
      setState(() {
        _savedName = trimmedName;
        _isSaving = false;
      });
    } on Object {
      if (!mounted) {
        return;
      }
      setState(() {
        _isSaving = false;
        _errorMessage = saveErrorMessage;
      });
    }
  }

  @override
  Widget build(BuildContext context) {
    final TextTheme textTheme = Theme.of(context).textTheme;
    final String displayName = ref.watch(userDisplayNameProvider);
    final String? email = ref.watch(userEmailProvider);
    final String? organization = ref.watch(userOrganizationProvider);

    _initializeFrom(displayName == fallbackDisplayName ? '' : displayName);

    return ProfileScaffold(
      title: 'Conta e login',
      ambient: const AmbientGreen(),
      child: ListView(
        key: const Key('account-list'),
        padding: const EdgeInsets.fromLTRB(20, 8, 20, 24),
        children: <Widget>[
          _NameEditor(
            controller: _nameController,
            hint: nameHint,
            isSaving: _isSaving,
            canSave: _canSave,
            errorMessage: _errorMessage,
            onChanged: (String _) => setState(() {}),
            onSave: _canSave ? _save : null,
          ),
          const SizedBox(height: 12),
          _ProfileField(label: 'E-mail', value: email ?? 'não informado'),
          const SizedBox(height: 12),
          _ProfileField(
            label: 'Instituição',
            value: organization ?? 'não informado',
          ),
          const SizedBox(height: 24),
          DecoratedBox(
            decoration: BoxDecoration(
              color: MateColors.white,
              borderRadius: BorderRadius.circular(16),
              border: Border.all(color: MateColors.hairline),
            ),
            child: Padding(
              padding: const EdgeInsets.all(16),
              child: Row(
                children: <Widget>[
                  const Icon(
                    Icons.lock_outline_rounded,
                    color: MateColors.brandGreen,
                    size: 20,
                  ),
                  const SizedBox(width: 12),
                  Expanded(
                    child: Text(
                      'Seu e-mail é gerenciado pela sua conta e não pode ser '
                      'alterado por aqui.',
                      style: textTheme.bodySmall?.copyWith(
                        fontSize: 12.5,
                        color: MateColors.inkSecondary,
                        height: 1.4,
                      ),
                    ),
                  ),
                ],
              ),
            ),
          ),
        ],
      ),
    );
  }
}

class _NameEditor extends StatelessWidget {
  const _NameEditor({
    required this.controller,
    required this.hint,
    required this.isSaving,
    required this.canSave,
    required this.errorMessage,
    required this.onChanged,
    required this.onSave,
  });

  final TextEditingController controller;
  final String hint;
  final bool isSaving;
  final bool canSave;
  final String? errorMessage;
  final ValueChanged<String> onChanged;
  final VoidCallback? onSave;

  @override
  Widget build(BuildContext context) {
    final TextTheme textTheme = Theme.of(context).textTheme;
    return DecoratedBox(
      decoration: BoxDecoration(
        color: MateColors.white,
        borderRadius: BorderRadius.circular(16),
        border: Border.all(color: MateColors.hairline),
      ),
      child: Padding(
        padding: const EdgeInsets.fromLTRB(16, 13, 16, 13),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: <Widget>[
            Text(
              'NOME',
              style: textTheme.labelSmall?.copyWith(
                color: MateColors.inkTertiary,
                fontSize: 11,
                fontWeight: FontWeight.w800,
                letterSpacing: 0.5,
              ),
            ),
            const SizedBox(height: 4),
            Row(
              children: <Widget>[
                Expanded(
                  child: TextField(
                    key: const Key('account-name-field'),
                    controller: controller,
                    enabled: !isSaving,
                    onChanged: onChanged,
                    textInputAction: TextInputAction.done,
                    onSubmitted: (String _) => onSave?.call(),
                    style: textTheme.titleSmall?.copyWith(
                      fontSize: 15,
                      fontWeight: FontWeight.w600,
                    ),
                    decoration: InputDecoration(
                      isDense: true,
                      contentPadding: EdgeInsets.zero,
                      border: InputBorder.none,
                      hintText: hint,
                      hintStyle: textTheme.titleSmall?.copyWith(
                        fontSize: 15,
                        fontWeight: FontWeight.w600,
                        color: MateColors.inkTertiary,
                      ),
                    ),
                  ),
                ),
                const SizedBox(width: 8),
                _SaveButton(
                  isSaving: isSaving,
                  onSave: canSave ? onSave : null,
                ),
              ],
            ),
            if (errorMessage != null) ...<Widget>[
              const SizedBox(height: 8),
              Text(
                errorMessage!,
                key: const Key('account-name-error'),
                style: textTheme.bodySmall?.copyWith(
                  fontSize: 12.5,
                  color: MateColors.terracotta,
                ),
              ),
            ],
          ],
        ),
      ),
    );
  }
}

class _SaveButton extends StatelessWidget {
  const _SaveButton({required this.isSaving, required this.onSave});

  final bool isSaving;
  final VoidCallback? onSave;

  @override
  Widget build(BuildContext context) {
    if (isSaving) {
      return const SizedBox(
        width: 20,
        height: 20,
        child: CircularProgressIndicator(
          strokeWidth: 2,
          color: MateColors.brandGreen,
        ),
      );
    }
    return TextButton(
      key: const Key('account-name-save'),
      onPressed: onSave,
      style: TextButton.styleFrom(
        foregroundColor: MateColors.brandGreen,
        padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 4),
        minimumSize: Size.zero,
        tapTargetSize: MaterialTapTargetSize.shrinkWrap,
      ),
      child: const Text(
        'Salvar',
        style: TextStyle(fontWeight: FontWeight.w700),
      ),
    );
  }
}

class _ProfileField extends StatelessWidget {
  const _ProfileField({required this.label, required this.value});

  final String label;
  final String value;

  @override
  Widget build(BuildContext context) {
    final TextTheme textTheme = Theme.of(context).textTheme;
    return DecoratedBox(
      decoration: BoxDecoration(
        color: MateColors.white,
        borderRadius: BorderRadius.circular(16),
        border: Border.all(color: MateColors.hairline),
      ),
      child: Padding(
        padding: const EdgeInsets.fromLTRB(16, 13, 16, 13),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: <Widget>[
            Text(
              label.toUpperCase(),
              style: textTheme.labelSmall?.copyWith(
                color: MateColors.inkTertiary,
                fontSize: 11,
                fontWeight: FontWeight.w800,
                letterSpacing: 0.5,
              ),
            ),
            const SizedBox(height: 4),
            Text(
              value,
              style: textTheme.titleSmall?.copyWith(
                fontSize: 15,
                fontWeight: FontWeight.w600,
              ),
            ),
          ],
        ),
      ),
    );
  }
}
