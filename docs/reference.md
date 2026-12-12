# DocSeek reference

1. [Glossary](#glossary)
2. [Query syntax](#query-syntax)
3. [Decisions](#decisions)

## Glossary

| Name | Meaning | Example |
|---|---|---|
| word | text as written in the file | `Running,` |
| token | piece cut out by the tokenizer | `running` |
| term | normalized token stored in the index | `run` |
| query | raw string the user types | `Running fast` |
| query terms | the query after the same analysis | `run`, `fast` |
| tf | times a term appears in one document | |
| df | documents that contain a term | |
| N | total indexed documents | |

In the index and ranking, always say **term**.

## Query syntax

| Query | Means | When |
|---|---|---|
| `java` | documents with `java` | now |
| `java search` | `java` OR `search` | now |
| `JAVA` | same as `java` | now |
| empty or `!!` | no results | now |
| `java AND search` | both terms | later |
| `NOT python` | all documents without `python` | later |
| `java NOT python` | same as `java AND NOT python` | later |
| `java OR NOT python` | `java`, or any document without `python` | later |
| `(java OR kotlin) AND test` | parentheses group | later |
| `"inverted index"` | exact phrase | later |
| `java and search` | lowercase `and`/`or`/`not` are words (stopwords) | later |

Priority: `NOT` first, then `AND`, then `OR` and space. Wrong syntax (unclosed `"` or `(`, extra `)`, empty `()`, operator with nothing on one side) is an error shown to the user. Empty queries and stopword-only queries are not errors, they give no results.

Every rule here has a test.

## Decisions

| Date | Decision | Why |
|---|---|---|
| 2026-11-23 | Space between terms means OR | a rare term never empties results, ranking puts best matches first |
| 2026-12-12 | Operators only in uppercase | lets users search the words `and`, `or`, `not` |
| 2026-12-12 | `NOT x` means all documents without `x` | normal boolean logic, `NOT` works alone and after `OR` |
| 2026-12-12 | Wrong query syntax is an error | the user sees the mistake instead of getting different results silently |
