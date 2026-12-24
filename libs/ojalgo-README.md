# ojAlgo 55.2.0

Source: https://github.com/optimatika/ojAlgo
Artifact: https://repo.maven.apache.org/maven2/org/ojalgo/ojalgo/55.2.0/ojalgo-55.2.0.jar
License: MIT.

The original local `ojalgo-55.2.0.jar` is retained for reproducibility. Runtime and compilation use `ae2ts-private-ojalgo-55.2.0.jar`, relocating packages from `org.ojalgo` to `org.ae2ts.internal.ojalgo` and the automatic module name to `org.ae2ts.internal.ojalgo`. This prevents a split-package/module collision with Data Energistics, which bundles ojAlgo 57.3.0. The 55.2.0 solver implementation and numerical constants are retained; only class/package references and related resource paths change. JointMaterialPlanner uses this private library to propose candidates and still checks integer conservation and executable prefixes independently.

The complete MIT notice remains in `ojalgo-LICENSE.txt` and `META-INF/licenses/ojalgo-LICENSE.txt` in the mod.

Private artifact SHA256: `6a9efe9ddbe636419d675249ad0a5fd40eaca7d9d6256d23335556a58437d5dd`.
