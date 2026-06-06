import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../../../core/theme/mate_colors.dart';
import '../../../core/theme/mate_typography.dart';
import '../../../shared/widgets/ambient_green.dart';
import '../../../shared/widgets/async_value_view.dart';
import '../../../shared/widgets/mate_progress_bar.dart';
import '../../../shared/widgets/progress_ring.dart';
import '../../../shared/widgets/topographic_texture.dart';
import '../../../shared/widgets/wave_edge.dart';
import '../../profile/presentation/profile_providers.dart';
import '../../progress/presentation/streak_providers.dart';
import '../domain/resume_target.dart';
import '../domain/subject_overview.dart';
import 'home_providers.dart';
import 'subject_accent.dart';

class AprenderScreen extends ConsumerWidget {
  const AprenderScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final AsyncValue<List<SubjectOverview>> overviews =
        ref.watch(subjectOverviewsProvider);

    return Scaffold(
      backgroundColor: MateColors.cream,
      body: Stack(
        children: <Widget>[
          const AmbientGreen(),
          SafeArea(
            bottom: false,
            left: false,
            right: false,
            child: AsyncValueView<List<SubjectOverview>>(
              value: overviews,
              onRetry: () => ref.invalidate(subjectOverviewsProvider),
              isEmpty: (List<SubjectOverview> items) => items.isEmpty,
              empty: () => const _AprenderEmpty(),
              data: (List<SubjectOverview> items) {
                return ListView(
                  key: const Key('subjects-list'),
                  padding: const EdgeInsets.fromLTRB(20, 16, 20, 24),
                  children: <Widget>[
                    const _Greeting(),
                    const SizedBox(height: 18),
                    const _ResumeHeroSection(),
                    Text(
                      'MATÉRIAS',
                      style: Theme.of(context).textTheme.labelSmall?.copyWith(
                            letterSpacing: 0.6,
                            fontSize: 12,
                            fontWeight: FontWeight.w800,
                          ),
                    ),
                    const SizedBox(height: 12),
                    _SubjectsGrid(overviews: items),
                  ],
                );
              },
            ),
          ),
        ],
      ),
    );
  }
}

class _Greeting extends ConsumerWidget {
  const _Greeting();

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final TextTheme textTheme = Theme.of(context).textTheme;
    final String name = ref.watch(userDisplayNameProvider);
    return Row(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: <Widget>[
        Expanded(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: <Widget>[
              Text(
                'Olá, $name',
                style: textTheme.headlineSmall?.copyWith(letterSpacing: -0.3),
              ),
              const SizedBox(height: 2),
              Text('O que vamos estudar hoje?', style: textTheme.bodyMedium),
            ],
          ),
        ),
        const _StreakChip(),
      ],
    );
  }
}

class _StreakChip extends ConsumerWidget {
  const _StreakChip();

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final int? streak = ref.watch(streakProvider).maybeWhen(
          data: (value) => value?.currentStreak,
          orElse: () => null,
        );
    if (streak == null) {
      return const SizedBox.shrink();
    }
    return Container(
      key: const Key('home-streak-chip'),
      padding: const EdgeInsets.fromLTRB(10, 7, 12, 7),
      decoration: BoxDecoration(
        color: MateColors.white,
        borderRadius: BorderRadius.circular(999),
        border: Border.all(color: MateColors.hairline),
      ),
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: <Widget>[
          const Icon(
            Icons.local_fire_department_rounded,
            color: Color(0xFFE8923A),
            size: 18,
          ),
          const SizedBox(width: 5),
          Text(
            '$streak',
            style: Theme.of(context).textTheme.titleMedium?.copyWith(
                  fontWeight: FontWeight.w800,
                  fontFeatures: const <FontFeature>[
                    FontFeature.tabularFigures(),
                  ],
                ),
          ),
        ],
      ),
    );
  }
}

class _ResumeHeroSection extends ConsumerWidget {
  const _ResumeHeroSection();

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final ResumeTarget? target = ref.watch(resumeTargetProvider).maybeWhen(
          data: (value) => value,
          orElse: () => null,
        );
    if (target == null) {
      return const SizedBox(height: 4);
    }
    return Padding(
      padding: const EdgeInsets.only(bottom: 22),
      child: _ResumeHero(target: target),
    );
  }
}

class _ResumeHero extends StatelessWidget {
  const _ResumeHero({required this.target});

  final ResumeTarget target;

  @override
  Widget build(BuildContext context) {
    final TextTheme textTheme = Theme.of(context).textTheme;
    final Color accent = SubjectAccent.forSubject(target.subjectName, 0);

    return Material(
      key: const Key('resume-hero'),
      color: MateColors.white,
      borderRadius: BorderRadius.circular(20),
      elevation: 0,
      child: InkWell(
        borderRadius: BorderRadius.circular(20),
        onTap: () => context.push('/lessons/${target.lessonId}'),
        child: DecoratedBox(
          decoration: BoxDecoration(
            borderRadius: BorderRadius.circular(20),
            border: Border.all(color: MateColors.hairline),
            boxShadow: const <BoxShadow>[
              BoxShadow(
                color: Color(0x12000000),
                blurRadius: 20,
                offset: Offset(0, 6),
              ),
            ],
          ),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: <Widget>[
              ClipRRect(
                borderRadius: const BorderRadius.vertical(
                  top: Radius.circular(20),
                ),
                child: Stack(
                  children: <Widget>[
                    Container(
                      width: double.infinity,
                      color: accent,
                      padding: const EdgeInsets.fromLTRB(18, 15, 18, 22),
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: <Widget>[
                          Text(
                            'CONTINUAR · ${target.subjectName} — base',
                            style: textTheme.labelSmall?.copyWith(
                              color: MateColors.white.withValues(alpha: 0.85),
                              fontSize: 11,
                              fontWeight: FontWeight.w800,
                              letterSpacing: 0.6,
                            ),
                          ),
                          const SizedBox(height: 3),
                          Text(
                            target.lessonTitle,
                            style: textTheme.titleLarge?.copyWith(
                              color: MateColors.white,
                              fontSize: 20,
                              letterSpacing: -0.3,
                            ),
                          ),
                        ],
                      ),
                    ),
                    Positioned(
                      right: -6,
                      bottom: -8,
                      child: Text(
                        SubjectAccent.monogram(target.subjectName),
                        style: MateTypography.wordmark(
                          fontSize: 92,
                          color: MateColors.white.withValues(alpha: 0.14),
                        ),
                      ),
                    ),
                    const Positioned(
                      left: 0,
                      right: 0,
                      bottom: 0,
                      child: WaveEdge(height: 15),
                    ),
                  ],
                ),
              ),
              Padding(
                padding: const EdgeInsets.fromLTRB(18, 14, 18, 16),
                child: Row(
                  children: <Widget>[
                    Expanded(
                      child: MateProgressBar(
                        value: target.completedLessons,
                        total: target.totalLessons,
                        color: accent,
                      ),
                    ),
                    const SizedBox(width: 10),
                    Text(
                      '${target.completedLessons}/${target.totalLessons}',
                      style: textTheme.labelMedium?.copyWith(
                        color: MateColors.inkTertiary,
                        fontFeatures: const <FontFeature>[
                          FontFeature.tabularFigures(),
                        ],
                      ),
                    ),
                    const SizedBox(width: 14),
                    _ResumeButton(accent: accent),
                  ],
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}

class _ResumeButton extends StatelessWidget {
  const _ResumeButton({required this.accent});

  final Color accent;

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 10),
      decoration: BoxDecoration(
        color: accent,
        borderRadius: BorderRadius.circular(10),
      ),
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: <Widget>[
          Text(
            'Retomar',
            style: Theme.of(context).textTheme.labelLarge?.copyWith(
                  color: MateColors.white,
                  fontSize: 14,
                ),
          ),
          const SizedBox(width: 6),
          const Icon(Icons.arrow_forward, color: MateColors.white, size: 16),
        ],
      ),
    );
  }
}

class _SubjectsGrid extends StatelessWidget {
  const _SubjectsGrid({required this.overviews});

  final List<SubjectOverview> overviews;

  @override
  Widget build(BuildContext context) {
    return GridView.builder(
      shrinkWrap: true,
      physics: const NeverScrollableScrollPhysics(),
      padding: EdgeInsets.zero,
      gridDelegate: const SliverGridDelegateWithFixedCrossAxisCount(
        crossAxisCount: 2,
        mainAxisSpacing: 12,
        crossAxisSpacing: 12,
        mainAxisExtent: 168,
      ),
      itemCount: overviews.length,
      itemBuilder: (BuildContext context, int index) {
        return _SubjectCard(overview: overviews[index], index: index);
      },
    );
  }
}

class _SubjectCard extends StatelessWidget {
  const _SubjectCard({required this.overview, required this.index});

  final SubjectOverview overview;
  final int index;

  @override
  Widget build(BuildContext context) {
    final TextTheme textTheme = Theme.of(context).textTheme;
    final String name = overview.subject.name;
    final Color accent = SubjectAccent.forSubject(name, index);
    final String letter = SubjectAccent.monogram(name);
    final bool inProgress = overview.inProgress;

    final String stat = inProgress
        ? '${overview.completedLessons} de ${overview.totalLessons} aulas'
        : '${overview.trackCount} '
            '${overview.trackCount == 1 ? 'trilha' : 'trilhas'}';

    return Material(
      color: MateColors.white,
      borderRadius: BorderRadius.circular(18),
      child: InkWell(
        key: Key('subject-card-${overview.subject.id}'),
        borderRadius: BorderRadius.circular(18),
        onTap: () => context.push('/subjects/${overview.subject.id}/tracks'),
        child: DecoratedBox(
          decoration: BoxDecoration(
            borderRadius: BorderRadius.circular(18),
            border: Border.all(color: MateColors.hairline),
          ),
          child: ClipRRect(
            borderRadius: BorderRadius.circular(18),
            child: TopographicTexture(
              color: accent,
              child: Padding(
                padding: const EdgeInsets.all(16),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: <Widget>[
                    MonogramRing(
                      letter: letter,
                      color: accent,
                      value: inProgress ? overview.completedLessons! : 0,
                      total: inProgress ? overview.totalLessons! : 1,
                    ),
                    const SizedBox(height: 13),
                    Flexible(
                      child: Text(
                        name,
                        style: textTheme.titleMedium,
                        maxLines: 2,
                        overflow: TextOverflow.ellipsis,
                      ),
                    ),
                    const SizedBox(height: 6),
                    Row(
                      children: <Widget>[
                        if (inProgress) ...<Widget>[
                          Container(
                            height: 6,
                            width: 6,
                            decoration: BoxDecoration(
                              color: accent,
                              shape: BoxShape.circle,
                            ),
                          ),
                          const SizedBox(width: 6),
                        ],
                        Flexible(
                          child: Text(
                            stat,
                            style: textTheme.labelMedium?.copyWith(
                              color:
                                  inProgress ? accent : MateColors.inkTertiary,
                            ),
                          ),
                        ),
                      ],
                    ),
                  ],
                ),
              ),
            ),
          ),
        ),
      ),
    );
  }
}

class _AprenderEmpty extends StatelessWidget {
  const _AprenderEmpty();

  @override
  Widget build(BuildContext context) {
    final TextTheme textTheme = Theme.of(context).textTheme;
    return Center(
      key: const Key('subjects-empty'),
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: 32),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: <Widget>[
            Container(
              height: 76,
              width: 76,
              decoration: const BoxDecoration(
                color: MateColors.brandGreenLight,
                shape: BoxShape.circle,
              ),
              child: const Icon(
                Icons.menu_book_outlined,
                color: MateColors.brandGreen,
                size: 34,
              ),
            ),
            const SizedBox(height: 18),
            Text(
              'Ainda não há matérias por aqui',
              style: textTheme.headlineSmall,
              textAlign: TextAlign.center,
            ),
            const SizedBox(height: 8),
            Text(
              'O conteúdo está sendo preparado…',
              style: textTheme.bodyMedium,
              textAlign: TextAlign.center,
            ),
          ],
        ),
      ),
    );
  }
}
