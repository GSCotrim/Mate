import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../../../core/theme/mate_colors.dart';
import '../../../shared/widgets/ambient_green.dart';
import '../../../shared/widgets/async_value_view.dart';
import '../../../shared/widgets/mate_badge.dart';
import '../../../shared/widgets/mate_progress_bar.dart';
import '../../../shared/widgets/monogram_chip.dart';
import '../../../shared/widgets/wave_edge.dart';
import '../domain/subject.dart';
import '../domain/track_overview.dart';
import 'catalog_providers.dart';
import 'home_providers.dart';
import 'subject_accent.dart';

class TracksScreen extends ConsumerWidget {
  const TracksScreen({required this.subjectId, super.key});

  final String subjectId;

  static const Color _notStartedHeader = Color(0xFF5F7D6E);
  static const String _fallbackTitle = 'Trilhas';

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final AsyncValue<List<TrackOverview>> tracks =
        ref.watch(tracksOverviewProvider(subjectId));
    final String subjectName = ref.watch(subjectByIdProvider(subjectId)).maybeWhen(
          data: (Subject? subject) => subject?.name ?? _fallbackTitle,
          orElse: () => _fallbackTitle,
        );
    final Color accent = SubjectAccent.forSubject(subjectName, 0);

    return Scaffold(
      backgroundColor: MateColors.cream,
      appBar: AppBar(
        backgroundColor: MateColors.cream,
        titleSpacing: 0,
        title: Row(
          children: <Widget>[
            MonogramChip(
              letter: SubjectAccent.monogram(subjectName),
              color: accent,
            ),
            const SizedBox(width: 10),
            Text(
              subjectName,
              style: Theme.of(context).textTheme.titleLarge,
            ),
          ],
        ),
      ),
      body: Stack(
        children: <Widget>[
          const AmbientGreen(),
          SafeArea(
            top: false,
            left: false,
            right: false,
            child: AsyncValueView<List<TrackOverview>>(
              value: tracks,
              onRetry: () {
                ref.invalidate(tracksProvider(subjectId));
                ref.invalidate(trackProgressProvider);
              },
              isEmpty: (List<TrackOverview> items) => items.isEmpty,
              empty: () => const _TracksEmpty(),
              data: (List<TrackOverview> items) {
                return ListView(
                  key: const Key('tracks-list'),
                  padding: const EdgeInsets.fromLTRB(20, 8, 20, 24),
                  children: <Widget>[
                    Padding(
                      padding: const EdgeInsets.only(bottom: 18),
                      child: Text(
                        'Escolha uma trilha — um caminho guiado de aulas '
                        'pela matéria.',
                        style: Theme.of(context).textTheme.bodyMedium,
                      ),
                    ),
                    for (int i = 0; i < items.length; i++) ...<Widget>[
                      _TrackCard(
                        overview: items[i],
                        notStartedHeader: _notStartedHeader,
                      ),
                      if (i != items.length - 1) const SizedBox(height: 14),
                    ],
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

class _TrackCard extends StatelessWidget {
  const _TrackCard({
    required this.overview,
    required this.notStartedHeader,
  });

  final TrackOverview overview;
  final Color notStartedHeader;

  @override
  Widget build(BuildContext context) {
    final TextTheme textTheme = Theme.of(context).textTheme;
    final bool started = overview.started;
    final Color header =
        started ? MateColors.brandGreen : notStartedHeader;
    final int total = overview.totalLessons;
    final int done = overview.completedLessons;

    return Material(
      color: MateColors.white,
      borderRadius: BorderRadius.circular(20),
      child: InkWell(
        key: Key('track-card-${overview.track.id}'),
        borderRadius: BorderRadius.circular(20),
        onTap: () => context.push('/tracks/${overview.track.id}'),
        child: DecoratedBox(
          decoration: BoxDecoration(
            borderRadius: BorderRadius.circular(20),
            border: Border.all(color: MateColors.hairline),
            boxShadow: const <BoxShadow>[
              BoxShadow(
                color: Color(0x0A000000),
                blurRadius: 2,
                offset: Offset(0, 1),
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
                      color: header,
                      padding: const EdgeInsets.fromLTRB(18, 15, 18, 20),
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: <Widget>[
                          Text(
                            'TRILHA · $total AULAS',
                            style: textTheme.labelSmall?.copyWith(
                              color: MateColors.white.withValues(alpha: 0.78),
                              fontSize: 11,
                              fontWeight: FontWeight.w800,
                              letterSpacing: 0.6,
                            ),
                          ),
                          const SizedBox(height: 3),
                          Text(
                            overview.track.title,
                            style: textTheme.titleLarge?.copyWith(
                              color: MateColors.white,
                              fontSize: 21,
                              letterSpacing: -0.3,
                            ),
                          ),
                        ],
                      ),
                    ),
                    const Positioned(
                      left: 0,
                      right: 0,
                      bottom: 0,
                      child: WaveEdge(height: 16),
                    ),
                  ],
                ),
              ),
              Padding(
                padding: const EdgeInsets.fromLTRB(18, 15, 18, 17),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: <Widget>[
                    if (overview.track.description != null)
                      Text(
                        overview.track.description!,
                        style: textTheme.bodyMedium?.copyWith(fontSize: 13.5),
                      ),
                    const SizedBox(height: 15),
                    Row(
                      children: <Widget>[
                        Expanded(
                          child: MateProgressBar(value: done, total: total),
                        ),
                        const SizedBox(width: 12),
                        Text(
                          '$done/$total',
                          style: textTheme.labelMedium?.copyWith(
                            fontSize: 12.5,
                            color: started
                                ? MateColors.brandGreen
                                : MateColors.inkTertiary,
                            fontFeatures: const <FontFeature>[
                              FontFeature.tabularFigures(),
                            ],
                          ),
                        ),
                      ],
                    ),
                    const SizedBox(height: 16),
                    Row(
                      mainAxisAlignment: MainAxisAlignment.spaceBetween,
                      children: <Widget>[
                        started
                            ? const MateBadge.inProgress()
                            : const MateBadge.notStarted(),
                        Row(
                          mainAxisSize: MainAxisSize.min,
                          children: <Widget>[
                            Text(
                              started ? 'Continuar' : 'Começar',
                              style: textTheme.labelLarge?.copyWith(
                                color: MateColors.brandGreen,
                                fontSize: 14,
                              ),
                            ),
                            const SizedBox(width: 5),
                            const Icon(
                              Icons.arrow_forward,
                              color: MateColors.brandGreen,
                              size: 16,
                            ),
                          ],
                        ),
                      ],
                    ),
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

class _TracksEmpty extends StatelessWidget {
  const _TracksEmpty();

  @override
  Widget build(BuildContext context) {
    final TextTheme textTheme = Theme.of(context).textTheme;
    return Center(
      key: const Key('tracks-empty'),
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
                Icons.route_outlined,
                color: MateColors.brandGreen,
                size: 34,
              ),
            ),
            const SizedBox(height: 18),
            Text(
              'Ainda não há trilhas por aqui',
              style: textTheme.headlineSmall,
              textAlign: TextAlign.center,
            ),
            const SizedBox(height: 8),
            Text(
              'Esta matéria está sendo preparada…',
              style: textTheme.bodyMedium,
              textAlign: TextAlign.center,
            ),
          ],
        ),
      ),
    );
  }
}
