# ADD 3.0 — Attribute-Driven Design Method

The ADD 3.0 method is a step-based approach for designing software architecture.
A design round is a sequence of design iterations; each iteration is focused on
achieving a specific goal (typically: satisfy a subset of the architectural drivers).

## The Seven Steps

**Step 1 — Review inputs.**
Review the inputs of the design problem and identify which requirements will be
treated as architectural drivers. Inputs include: the design purpose, primary
functional requirements, quality attribute scenarios, architectural concerns
(CRN), and constraints (CON).

**Step 2 — Establish iteration goal by selecting drivers.**
Select the subset of drivers that this iteration will address. State the iteration
goal explicitly. The drivers for an iteration are derived from the inputs; do not
invent drivers.

**Step 3 — Choose one or more elements of the system to refine.**
The core design activity starts here. Select the elements relevant to satisfying
the chosen drivers. For greenfield development, the first iteration may begin by
establishing the system context and selecting the only element available — the
system itself — to be refined by decomposition. In subsequent iterations, refine
elements identified in previous iterations.

**Step 4 — Choose one or more design concepts that satisfy the selected drivers.**
Identify candidate design concepts that can realize the iteration goal, and
choose among them. Justify the choice with respect to the drivers, concerns, and
constraints. Trade-offs must be made explicit.

**Step 5 — Instantiate architectural elements, assign responsibilities, and define interfaces.**
Based on the chosen design concepts, instantiate architectural elements. Assign
responsibilities to each element and define the interfaces between them.

**Step 6 — Sketch views and record design decisions.**
Produce one or more views of the (partial) architecture using Mermaid or
PlantUML code. Record the design decisions made and the rationale behind them.

**Step 7 — Perform analysis of current design and review iteration goal and design purpose.**
Analyze the current design against the iteration goal and the overall design
purpose. For each driver in scope of the iteration, judge whether it is
satisfied, partially satisfied, or unsatisfied, and explain why. List residual
issues that need to be addressed in subsequent iterations.
