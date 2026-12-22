type Item = { id: number; parentId?: number };

export function inTreeOrder<T extends Item>(categories: T[]): T[] {
  return categories
    .filter(({ parentId }) => !parentId)
    .flatMap((root) => [root, ...categories.filter(({ parentId }) => parentId === root.id)]);
}
