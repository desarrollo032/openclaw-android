/**
 * Navigate helper — separated from router.tsx for fast-refresh compatibility.
 */
export function navigate(hash: string) {
  window.location.hash = hash
}
