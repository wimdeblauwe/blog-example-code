# Getting Started

### Reference Documentation
For further reference, please consider the following sections:

* [Official Apache Maven documentation](https://maven.apache.org/guides/index.html)
* [Spring Boot Maven Plugin Reference Guide](https://docs.spring.io/spring-boot/4.1.2/maven-plugin)
* [Create an OCI image](https://docs.spring.io/spring-boot/4.1.2/maven-plugin/build-image.html)
* [Thymeleaf](https://docs.spring.io/spring-boot/4.1.2/reference/web/servlet.html#web.servlet.spring-mvc.template-engines)
* [Spring Web](https://docs.spring.io/spring-boot/4.1.2/reference/web/servlet.html)

### Guides
The following guides illustrate how to use some features concretely:

* [Handling Form Submission](https://spring.io/guides/gs/handling-form-submission/)
* [Building a RESTful Web Service](https://spring.io/guides/gs/rest-service/)
* [Serving Web Content with Spring MVC](https://spring.io/guides/gs/serving-web-content/)
* [Building REST services with Spring](https://spring.io/guides/tutorials/rest/)

### Maven Parent overrides

Due to Maven's design, elements are inherited from the parent POM to the project POM.
While most of the inheritance is fine, it also inherits unwanted elements like `<license>` and `<developers>` from the parent.
To prevent this, the project POM contains empty overrides for these elements.
If you manually switch to a different parent and actually want the inheritance, you need to remove those overrides.

# Live reload setup

This project uses Vite to have live reloading.

Use the following steps to get it working:

1. Start the Vite development server with `pnpm run dev`.
2. Run the Spring Boot application with the `local` profile. You can do this from your IDE,
or via the command line using `mvn spring-boot:run -Dspring-boot.run.profiles=local`.
3. Open your browser at http://localhost:8080

You should now be able to change any HTML or CSS and have the browser reload upon saving the file.

PS: It is also possible to use the URL that Vite uses (Usually http://localhost:5173) given the
Spring Boot application runs on port 8080. If another port is used, you will need to edit `vite.config.js`.

## pnpm: `allowBuilds`

Your project contains a `pnpm-workspace.yaml` with an `allowBuilds` entry. From pnpm 10, install
scripts of dependencies (used by native packages such as `@tailwindcss/oxide`, `lightningcss`,
`esbuild` to fetch their native binaries) are blocked by default for security reasons — see
https://pnpm.io/settings#allowbuilds for details.

The list pre-populates the packages used by the generated project so the first build runs without
manual approval. The same list is repeated under `onlyBuiltDependencies`, which is what pnpm 10
reads; pnpm 11 and later only use `allowBuilds`. You can:

* Add more packages to the list as you introduce dependencies that need build scripts.
* Remove `onlyBuiltDependencies` if everybody on the project uses pnpm 11 or later.
* Remove the entries if you prefer pnpm's interactive `pnpm approve-builds` workflow.
* Audit the list periodically — anything in it can run arbitrary scripts during install.

## Shadleaf

The project uses [Shadleaf](https://shadleaf.dev) components. The `sl/layout` fragments in
`layout/main.html` include the theme script and Shadleaf's CSS and JavaScript.
See https://shadleaf.dev/current/components/ for all available components.

Shadleaf also loads Alpine.js, so you can use Alpine in your own markup without adding it yourself.
To register your own Alpine components, listen for `alpine:init` in a script that is placed
*before* the `sl/layout :: assets` fragment. See https://shadleaf.dev/current/guides/alpine/

Because the project compiles Tailwind CSS itself, `shadleaf.assets.variant=embedded` is set in
`application.properties`, and `application.css` maps Shadleaf's tokens onto Tailwind utilities
(e.g. `bg-primary`, `text-muted-foreground`). See https://shadleaf.dev/current/guides/tailwind/
