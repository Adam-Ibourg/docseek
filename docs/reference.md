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
| `java NOT python` | `java` without `python` | later |
| `"inverted index"` | exact phrase | later |

Every rule here has a test.

## Decisions

| Date | Decision | Why |
|---|---|---|
| 2026-11-23 | Space between terms means OR | a rare term never empties results, ranking puts best matches first |
