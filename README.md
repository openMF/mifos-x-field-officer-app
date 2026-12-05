<div align="center">
<img src="https://user-images.githubusercontent.com/37406965/51083189-d5dc3a80-173b-11e9-8ca0-28015e0893ac.png" alt="Mifos X Field Officer App" />

# Mifos X Field Officer Application for MifosX Application

This Kotlin Multiplatform application is built on the powerful [MifosX](https://mifosforge.jira.com/wiki/spaces/MIFOSX/overview) platform and written in Kotlin. MifosX is a comprehensive core banking platform designed for field officers to efficiently process transactions, manage client data, track center records, group details, and handle various types of accounts such as loans, savings, and recurring accounts. The application's primary goal is to streamline field operations, making them easier and more efficient.

One of the standout features of this application is its offline capability, allowing officers to connect with clients and provide financial support even in remote areas. This ensures that clients in underserved areas can still access the financial services they need.

![Kotlin](https://img.shields.io/badge/kotlin-%237F52FF.svg?style=flat-square&logo=kotlin&logoColor=white)
![Kotlin Multiplatform](https://img.shields.io/badge/Kotlin%20Multiplatform-4c8d3f?style=flat-square&logo=kotlin&logoColor=white)
![Android](https://img.shields.io/badge/Android-3DDC84?style=flat-square&logo=android&logoColor=white)

[![Web App](https://img.shields.io/badge/Web%20App-Open-F38020?style=flat-square&logo=cloudflare&logoColor=white)](https://mifos-x-field-officer.pages.dev/)

[![PRs Welcome](https://img.shields.io/badge/PRs-welcome-brightgreen.svg?style=flat-square)](http://makeapullrequest.com)
[![License](https://img.shields.io/github/license/openMF/mifos-x-field-officer-app)](https://github.com/openMF/mifos-x-field-officer-app/blob/dev/LICENSE)
[![Release](https://img.shields.io/github/v/release/openMF/mifos-x-field-officer-app)](https://github.com/openMF/mifos-x-field-officer-app/releases)


[![PR Checks](https://github.com/openMF/mifos-x-field-officer-app/actions/workflows/pr-check.yml/badge.svg)](https://github.com/openMF/mifos-x-field-officer-app/actions/workflows/pr-check.yml)
[![Slack](https://img.shields.io/badge/Slack-4A154B?style=flat-square&logo=slack&logoColor=white)](https://join.slack.com/t/mifos/shared_invite/zt-2wvi9t82t-DuSBdqdQVOY9fsqsLjkKPA)
[![Jira](https://img.shields.io/badge/jira-%230A0FFF.svg?style=flat-square&logo=jira&logoColor=white)](https://mifosforge.jira.com/jira/software/c/projects/MIFOSAC/issues/?filter=allissues&jql=project%20%3D%20%22MM%22%20ORDER%20BY%20created%20DESC)
</div>

> \[!Note]
> **We're moving towards to Jira for issue tracking. Please use [Jira](https://mifosforge.jira.com/jira/software/c/projects/MIFOSAC/issues/) for issue tracking.**
> **And Join our [slack](https://join.slack.com/t/mifos/shared_invite/zt-2wvi9t82t-DuSBdqdQVOY9fsqsLjkKPA) community channel `mifos-x-field-officer-app` to discuss all things about Android Client development. Please keep discussions focused and avoid cross-posting across channels.**

## Try it on the web
The web build runs at **https://mifos-x-field-officer.pages.dev/** — sign in with the demo credentials below.

## Demo Credentials
Access the Field Officer (Android Client) demo credentials on our [Jira Wiki page](https://mifosforge.jira.com/wiki/spaces/MP/pages/4537024513/Welcome+to+the+Mifos+Mobile+Apps+Community#%F0%9F%93%B1-Mifos-X-Field-Officer-App.1).

## How to Contribute
Thank you for your interest in contributing to the Field officer project by Mifos! We welcome all contributions and encourage you to follow these guidelines to ensure a smooth and efficient collaboration process.
To get started, please refer to the [Contribution Guide](https://github.com/openMF/mifos-x-field-officer-app/wiki/Contribution-Guide) for detailed instructions on how to contribute to the project.

## Branch Policy
For development purposes, always pull from the **dev** branch, as all contributions and updates are merged into this branch. Upon completion of development, changes are subsequently merged into the **master** branch, which represents the stable and bug-free version of the code

## Development Setup
Please refer to the  [Development Setup Guide](https://github.com/openMF/mifos-x-field-officer-app/wiki/Set-up-an-environment) for detailed instructions on configuring the development environment.

## Committing Your Changes
After making changes in your local repository, you will need to commit them to your GitHub repository.
If you are unfamiliar with the process of committing changes, please refer to the [Committing Your Changes](https://github.com/openMF/mifos-x-field-officer-app/wiki/Committing-Your-Changes) guide.

## Squashing Your Commits
To ensure a clean and organized Git history, contributors are encouraged to squash their commits before merging. Instructions on how to squash commits can be found in the [Squashing Your Commits](https://github.com/openMF/mifos-x-field-officer-app/wiki/Squashing-Your-Commits) guide.

## Resolving Merge Conflicts
Occasionally, merge conflicts may arise when your pull request is being reviewed. These conflicts need to be resolved manually.
To learn how to resolve merge conflicts, please refer to the [Solving Merge Conflicts](https://github.com/openMF/mifos-x-field-officer-app/wiki/Solving-Merge-Conflicts) guide

## Role-based Access
Users see only what their Fineract role allows: no tab, link or button for a feature or action the role does not have. Every check reads one source of truth — the **whole Fineract permission catalogue** (741 permissions), generated into `core/model` — and every permission has one status (implemented, planned, backlog or not in this app) in [`SCOPE.md`](core/model/permission-catalogue/SCOPE.md); *implemented* is derived from the code.

In the app, **Profile → Roles → What your role can do** shows every permission the signed-in user holds: available now, coming soon, or in the web app.

Adding a feature needs no permission work: gate its controls with `AppFeature` + `UserAction`, delete its rows from `scope.tsv`, and run `scope.py`. Full guide: [Role-based Access and All Features](https://github.com/openMF/mifos-x-field-officer-app/wiki/Role-based-Access-and-All-Features) (wiki) and [`core/model/permission-catalogue/README.md`](core/model/permission-catalogue/README.md).

## Code of Conduct
Mifos has adopted a Code of Conduct that we expect project participants to adhere to. Please read [the full text](CODE_OF_CONDUCT.md) so that you can understand what actions will and will not be tolerated.

## Wiki

Please visit our [Wiki](https://github.com/openMF/mifos-x-field-officer-app/wiki) page for a detailed overview of the project's architecture and guidelines. Explore further to gain a deeper understanding of our project.

## License

This project is licensed under the open source [MPL V2](https://github.com/openMF/mifos-x-field-officer-app/blob/dev/LICENSE).

## Contributors

Special thanks to the incredible code contributors who continue to drive this project forward.

<a href="https://github.com/openMF/mifos-x-field-officer-app/graphs/contributors">
  <img src="https://contrib.rocks/image?repo=openMF/mifos-x-field-officer-app" />
</a>
