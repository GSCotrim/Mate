enum TrilhaNodeState { done, current, locked }

TrilhaNodeState trilhaNodeStateFor(int index, int completed) {
  if (index < completed) {
    return TrilhaNodeState.done;
  }
  if (index == completed) {
    return TrilhaNodeState.current;
  }
  return TrilhaNodeState.locked;
}
