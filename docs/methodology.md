# Methodology

ChineseReads did not follow one specific classical methodology, but a set of practices chosen to put the product into production and validate it with real users. Development was **iterative and incremental**: the application grew through small changes, each one merged and deployed on its own. It was guided by two ideas of the [Agile Manifesto](https://agilemanifesto.org) — delivering working software frequently and responding to change. The closest methodology is **XP (Extreme Programming)**, from which the project takes two practices: small releases and automated testing.

## Phases

The work did not follow a closed plan from the start. It advanced in phases, and the move from one to the next was set by the state of the product: first the idea was checked with a prototype, then an application that could be published was built, and finally it was validated with real users.

| Phase | Dates | Content |
|---|---|---|
| 1 | June – August 2025 | Definition of the functionalities. A [prototype](https://github.com/josevictorgarcia/chinesetexts) was built to check the idea and decide what the application should offer. |
| 2 | February 2026 | Set-up of the technologies and the development tools. |
| 3 | February – April 2026 | Development of the base of the application and first publication on the Internet. |
| 4 | July 2026 | Development of the rest of the functionalities and preparation of the launch. Promotion of the application started at the end of the month. |
| 5 | August – October 2026 | Validation of the application with real users and improvements based on its use. Version 1.0.0. |
| 6 | November – December 2026 | Thesis. |
| 7 | After the thesis | Preparation of the defence. |

Phases 3, 4 and 5 are the iterative and incremental development of the application. There were two pauses between phases: from August 2025 to February 2026 (a semester of studies in China) and in May and June 2026.

## Task Management

The unit of work is the **pull request**: every task is developed on its own branch and merged through a pull request whose title summarizes the change and, in most cases, includes a description. The pull requests of the repository are therefore the record of the work done. Tasks came from four sources:

- **The initial objectives and the author's own judgement**, as developer of the application and as a student of Chinese.
- **The promotion strategy.** Since late July 2026 the application has been promoted with the help of content creators who teach Chinese on social media. The learn-to-read tutorial, for example, came out of that collaboration.
- **Messages from users**, received by email or through that collaboration, mostly about payment methods.
- **Usage data.** The activity metrics of the admin panel showed, for example, that few registered users got as far as saving their first word, and the process was simplified.

Each proposal was assessed before becoming a task, considering how useful it was for users as a whole, the effort it required and the risk for the application in production.

## Git Workflow

The branching strategy follows [GitHub Flow](https://docs.github.com/get-started/using-github/github-flow):

- `main` — the only permanent branch; production is deployed from it. It only receives changes through pull requests.
- `<type>/<name>` — one short-lived branch per change, where the type is usually `feature`, `fix`, `docs` or `chore`. It is deleted after merging.

```bash
git checkout -b feature/my-feature
# ... develop and commit ...
git push -u origin feature/my-feature
# Open a pull request → CI checks → merge into main
git checkout main && git pull
```

## Commit Convention

Since July 2026, commit messages follow the [Conventional Commits](https://www.conventionalcommits.org) format:

| Prefix | Meaning |
|---|---|
| `feat:` | New feature |
| `fix:` | Bug fix |
| `docs:` | Documentation |
| `test:` | Tests |
| `refactor:` | Code refactoring without behaviour change |
| `style:` | Visual / styling changes without behaviour change |
| `content:` | Copy and content updates (UI texts, legal pages) |
| `chore:` | Build, config, dependencies |

## Continuous Integration and Deployment

A GitHub Actions workflow runs all the automated tests (backend, frontend and AI microservice) on every pull request to `main` and on every push to `main`. Deployment is manual: once a change is merged, it is deployed to production with a script and checked there (see the [Development Guide](dev-guide.md#deployment)). Continuous delivery is future work.
