import 'package:flutter/material.dart';

import '../../core/theme/mate_colors.dart';

class MateNavTab {
  const MateNavTab({
    required this.id,
    required this.label,
    required this.icon,
    required this.activeIcon,
  });

  final String id;
  final String label;
  final IconData icon;
  final IconData activeIcon;
}

const List<MateNavTab> mateNavTabs = <MateNavTab>[
  MateNavTab(
    id: 'aprender',
    label: 'Aprender',
    icon: Icons.menu_book_outlined,
    activeIcon: Icons.menu_book_rounded,
  ),
  MateNavTab(
    id: 'vestibular',
    label: 'Vestibular',
    icon: Icons.adjust_outlined,
    activeIcon: Icons.adjust_rounded,
  ),
  MateNavTab(
    id: 'ofensiva',
    label: 'Ofensiva',
    icon: Icons.local_fire_department_outlined,
    activeIcon: Icons.local_fire_department_rounded,
  ),
  MateNavTab(
    id: 'perfil',
    label: 'Perfil',
    icon: Icons.person_outline_rounded,
    activeIcon: Icons.person_rounded,
  ),
];

class MateBottomNav extends StatelessWidget {
  const MateBottomNav({
    required this.currentIndex,
    required this.onTap,
    super.key,
  });

  static const Color _inactive = Color(0xFFB7B5AD);

  final int currentIndex;
  final ValueChanged<int> onTap;

  @override
  Widget build(BuildContext context) {
    final TextTheme textTheme = Theme.of(context).textTheme;

    return Container(
      color: MateColors.white,
      child: SafeArea(
        top: false,
        left: false,
        right: false,
        child: Container(
          decoration: const BoxDecoration(
            color: MateColors.white,
            border: Border(top: BorderSide(color: MateColors.hairline)),
          ),
          padding: const EdgeInsets.symmetric(vertical: 10, horizontal: 8),
          child: Row(
            children: <Widget>[
              for (int i = 0; i < mateNavTabs.length; i++)
                Expanded(
                  child: _NavItem(
                    tab: mateNavTabs[i],
                    active: i == currentIndex,
                    textTheme: textTheme,
                    onTap: () => onTap(i),
                  ),
                ),
            ],
          ),
        ),
      ),
    );
  }
}

class _NavItem extends StatelessWidget {
  const _NavItem({
    required this.tab,
    required this.active,
    required this.textTheme,
    required this.onTap,
  });

  final MateNavTab tab;
  final bool active;
  final TextTheme textTheme;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final Color color =
        active ? MateColors.brandGreen : MateBottomNav._inactive;

    return InkWell(
      key: Key('nav-tab-${tab.id}'),
      onTap: onTap,
      borderRadius: BorderRadius.circular(12),
      child: Padding(
        padding: const EdgeInsets.symmetric(vertical: 4),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: <Widget>[
            Icon(active ? tab.activeIcon : tab.icon, color: color, size: 24),
            const SizedBox(height: 4),
            Text(
              tab.label,
              maxLines: 1,
              overflow: TextOverflow.ellipsis,
              style: textTheme.labelSmall?.copyWith(
                color: color,
                fontSize: 11,
                fontWeight: active ? FontWeight.w700 : FontWeight.w500,
              ),
            ),
          ],
        ),
      ),
    );
  }
}
