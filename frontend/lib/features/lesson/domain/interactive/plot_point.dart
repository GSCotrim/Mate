class PlotPoint {
  const PlotPoint(this.x, this.y);

  final double x;
  final double y;

  @override
  bool operator ==(Object other) {
    return other is PlotPoint && other.x == x && other.y == y;
  }

  @override
  int get hashCode => Object.hash(x, y);
}
