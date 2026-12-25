# Play build with its own duas (31 Oct to 3 Nov 2026)

## Content: the same as the GitHub build (since 3 Nov 2026)

From 31 Oct to 3 Nov the Play build had its own copy of the duas ("Plan B": no hisnmuslim.com
English, the 5 rows with only that English left out, and its own `methodology_reviewer` in
`src/release`), because IslamHouse hadn't answered the licence request. Their reply allows Google
Play (summary: [islamhouse-licence-request.md](islamhouse-licence-request.md), "Reply"), so the
owner chose (3 Nov, decision page https://claude.ai/artifact/4QQtVz85R8KrGWNZHBU4XM) to ship the
same `content/duas.json` and credits in every build. `content/play/`, `ContentAssetsTask.duasFile`,
the `src/release` strings and screenshot 143 are gone. The release workflow still builds the AAB
(artifact `play-bundle`).

If IslamHouse ever withdraws permission, the removed code is in git history (#118, #124).
