Generate {count} practice questions from this lecture content. Use MCQ (4 options) or TRUE_FALSE (2 options: ["True", "False"]).

CONTENT:
{content}

Rules:
- Every question must be directly answerable from the content.
- Include sourceTimestampSec (integer seconds) of the source material.
- Provide a clear explanation for the correct answer.
- Difficulty: EASY, MEDIUM, or HARD.
- CRITICAL: correctIndex is 0-based! For 4 options, correctIndex MUST be 0, 1, 2, or 3. For 2 options (["True", "False"]), correctIndex MUST be 0 or 1 (never 2 or higher).

Respond with ONLY a valid JSON object matching this format:
{format}
