# Release signing

GitHub Release APKs are signed with a private key that is not in this repository.

The installed v1.3.2 app still trusts the public `app/debug.keystore` certificate. Version 1.3.3 is the rotation release: it carries an APK Signature Scheme v3 lineage from that old certificate to the new one, with rollback to the old certificate disabled. The old certificate keeps the permission capability because the app declares a signature permission that the update must redeclare. After that update, Android rejects APKs signed only with the old key.

## Secret

Create exactly one repository Actions secret:

- Name: `RELEASE_SIGNING_KEY`
- Value: the standard Base64 encoding of a PKCS#12 file that contains one RSA release key. No PEM headers, no extra labels.

The PKCS#12 password and key alias are not separate secrets. `tools/sign-release.sh` opens the store with the fixed password `mental-math-release` and the alias `release`.

Do not put this value in the repository, in workflow logs, or in Actions artifacts.

## Pin

`signing/release-cert.sha256` must contain the SHA-256 fingerprint of the release certificate as 64 lowercase hex characters and nothing else.

Production signing fails while this file is `UNSET`, and fails if the secret produces a different certificate. The fingerprint is public. It is not a substitute for the secret.

## One-time setup before merge

On a trusted machine, not in CI:

```bash
tools/create-release-keystore.sh
```

That writes `signing/release.p12` (gitignored) and prints the certificate SHA-256. Then:

1. In the GitHub repository, open Settings → Secrets and variables → Actions → New repository secret.
2. Name the secret `RELEASE_SIGNING_KEY`.
3. Set the value to the output of `base64 -w0 signing/release.p12`.
4. Replace `signing/release-cert.sha256` with the printed fingerprint and commit that file.
5. Store `signing/release.p12` somewhere private. It is the backup.
6. Merge only after the secret and the pin are both in place. A merge to `main` publishes a GitHub Release.

Pull request builds ignore `RELEASE_SIGNING_KEY`. They sign with a throwaway key so CI can run without the production secret.
