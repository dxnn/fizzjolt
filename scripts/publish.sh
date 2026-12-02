#!/bin/sh
# Push the fix branches and open the PRs and issues in catalog/ on GitHub.
#
#   scripts/publish.sh [--dry-run] [--remote NAME] [--repo OWNER/REPO]
#                      [--only prs|issues]
#
# --remote   the git remote in the jolt checkout to push branches to (default
#            origin). A fork works: the PR head becomes FORK-OWNER:branch.
# --repo     where PRs and issues are opened (default jolt-lang/jolt).
# --dry-run  print what would run, push and create nothing.
#
# Each catalog/prs/*.md starts with a header, then a blank line, then the body:
#   branch: fix/cat-mapcat-reduced
#   title: Stop cat and the mapcat transducer at reduced
# Each catalog/issues/*.md has the same shape with only a title line.
#
# It is safe to run twice: a branch already pushed is pushed again (a no-op
# when unchanged), and a PR or issue whose title is already open on the repo is
# skipped. Every body goes through jolt's tools/attributioncheck.sh first, as
# jolt's CI does with PR descriptions.
set -eu

here=$(cd "$(dirname "$0")/.." && pwd)
jolt=${JOLT_CHECKOUT:-$here/../jolt}
remote=origin
repo=jolt-lang/jolt
dry=
only=

while [ $# -gt 0 ]; do
  case "$1" in
    --dry-run) dry=1 ;;
    --remote) remote=$2; shift ;;
    --repo) repo=$2; shift ;;
    --only) only=$2; shift ;;
    *) echo "unknown argument: $1" >&2; exit 2 ;;
  esac
  shift
done

run() {
  if [ -n "$dry" ]; then printf 'would run:'; printf ' %s' "$@"; printf '\n'; else "$@"; fi
}

header() { sed -n "s/^$2: *//p" "$1" | head -n 1; }
body_of() { awk 'started { print; next } /^$/ { started = 1 }' "$1"; }

command -v gh >/dev/null || { echo "gh is not installed" >&2; exit 1; }
[ -n "$dry" ] || gh auth status >/dev/null 2>&1 || { echo "gh is not logged in: run gh auth login" >&2; exit 1; }
[ -d "$jolt/.git" ] || { echo "no jolt checkout at $jolt (set JOLT_CHECKOUT)" >&2; exit 1; }

# The owner a pushed branch lives under: the remote's, which differs from
# --repo's when pushing to a fork.
url=$(git -C "$jolt" remote get-url "$remote")
owner=$(printf '%s\n' "$url" | sed -E 's#^(git@[^:]+:|https?://[^/]+/)##; s#/.*##')

tmpbody=$(mktemp "${TMPDIR:-/tmp}/publish-body.XXXXXX")
trap 'rm -f "$tmpbody"' EXIT

check_body() {
  if ! "$jolt/tools/attributioncheck.sh" --text < "$1"; then
    echo "refusing $2: its body carries attribution jolt's CI rejects" >&2
    exit 1
  fi
}

exists() { # kind title
  gh "$1" list --repo "$repo" --state open --search "\"$2\" in:title" --json title \
    --jq ".[] | select(.title == \"$2\") | .title" 2>/dev/null | grep -q .
}

if [ "$only" != issues ]; then
  for f in "$here"/catalog/prs/*.md; do
    branch=$(header "$f" branch)
    title=$(header "$f" title)
    [ -n "$branch" ] && [ -n "$title" ] || { echo "skipping $f: no branch or title header" >&2; continue; }
    git -C "$jolt" rev-parse --verify --quiet "refs/heads/$branch" >/dev/null ||
      { echo "skipping $f: no local branch $branch" >&2; continue; }
    body_of "$f" > "$tmpbody"
    check_body "$tmpbody" "$f"
    run git -C "$jolt" push "$remote" "$branch"
    if [ -z "$dry" ] && exists pr "$title"; then
      echo "PR already open: $title"
    else
      run gh pr create --repo "$repo" --base main --head "$owner:$branch" \
        --title "$title" --body-file "$tmpbody"
    fi
  done
fi

if [ "$only" != prs ]; then
  for f in "$here"/catalog/issues/*.md; do
    title=$(header "$f" title)
    [ -n "$title" ] || { echo "skipping $f: no title header" >&2; continue; }
    body_of "$f" > "$tmpbody"
    check_body "$tmpbody" "$f"
    if [ -z "$dry" ] && exists issue "$title"; then
      echo "issue already open: $title"
    else
      run gh issue create --repo "$repo" --title "$title" --body-file "$tmpbody"
    fi
  done
fi
