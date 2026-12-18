/** Shape the Android app expects from `GET /api/partsync`. */
export const PARTSYNC_HEADER = "X-PartSync";

export function partsyncIdentity(name: string) {
  const trimmed = name.trim();
  return {
    app: "partsync" as const,
    name: trimmed || "PartSync",
  };
}
