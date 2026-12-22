const TEST = "[.]test[.]tsx?$";

const config = {
  forbidden: [
    {
      name: "no-cycles",
      severity: "error",
      comment:
        "Files must not import each other in a circle. FIX: move the shared part into its own file.",
      from: {},
      to: { circular: true },
    },
    {
      name: "ui-without-data",
      severity: "error",
      comment:
        "Shared components only draw what they are given. FIX: load the data in src/features and pass it in as props.",
      from: { path: "^src/components/" },
      to: { path: "^src/(app|features)/|^src/lib/(http|session|server-api|query-client)[.]" },
    },
    {
      name: "lib-is-the-lowest-layer",
      severity: "error",
      comment:
        "src/lib knows nothing about screens. FIX: pass the value in as an argument, or move this file into the feature.",
      from: { path: "^src/lib/" },
      to: { path: "^src/(app|features|components)/" },
    },
    {
      name: "features-do-not-know-pages",
      severity: "error",
      comment: "Pages use features, never the reverse. FIX: move the shared part into the feature.",
      from: { path: "^src/features/" },
      to: { path: "^src/app/" },
    },
    {
      name: "features-are-separate",
      severity: "error",
      comment:
        "A feature does not import another feature. FIX: combine both in the page, or move the shared part to src/components or src/lib.",
      from: { path: "^src/features/([^/]+)/" },
      to: { path: "^src/features/", pathNot: "^src/features/$1/" },
    },
    {
      name: "no-dev-packages",
      severity: "error",
      comment:
        "Development packages are missing in production. FIX: use a package from dependencies.",
      from: { path: "^src/", pathNot: [TEST, "^src/test/"] },
      to: { dependencyTypes: ["npm-dev"], dependencyTypesNot: ["type-only"] },
    },
  ],
  options: {
    doNotFollow: { path: "node_modules" },
    exclude: { path: "^src/test/boundaries/" },
    tsPreCompilationDeps: true,
    tsConfig: { fileName: "tsconfig.json" },
    enhancedResolveOptions: { conditionNames: ["import", "node", "default", "types"] },
  },
};

export default config;
