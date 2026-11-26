# Contributing

Thanks for helping improve ZonePractice Pro.

## Workflow

1. Fork the repository.
2. Create a branch from `dev`.
3. Make focused changes and add tests where it makes sense.
4. Run the checks below.
5. Open a pull request against `dev`.

## Commit messages

Use [Conventional Commits](https://www.conventionalcommits.org/) with a scope, for example:

- `feat(queue): add ranked queue timeout`
- `fix(arena): restore blocks after build match`

The changelog is generated from these messages.

## Checks

```bash
./gradlew build           # compiles, runs the tests and the plugin tests
./gradlew spotlessApply   # formats the Java files you changed
```

JDK 25 is required. The Gradle wrapper downloads everything else.

## Contribution terms

By submitting a contribution you agree to the terms in Section 3 of [LICENSE](LICENSE).
