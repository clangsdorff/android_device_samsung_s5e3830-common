# OTA for Evolution X (cnb / 17.0)

1. Create a public GitHub repo named `Ota` with a `main` branch.
2. Put your username in `OTA_GITHUB_USER` in `common.mk`.
3. Build, then flash that build once by hand (recovery). It now checks your repo.
4. For each new release: build again, upload the zip to a public HTTPS host, then run

       python3 ota/make-ota-json.py <zip> <download url> <path to Ota repo>/builds

5. Commit and push `builds/a13.json` or `builds/a14.json`.

Rules:
- Sign every release with the same keys.
- Don't rename the zip.
- GitHub Releases only takes files under 2 GiB. SourceForge works for bigger zips.
