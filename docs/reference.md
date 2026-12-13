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
| `java AND search` | both terms | now |
| `NOT python` | all documents without `python` | now |
| `java NOT python` | same as `java AND NOT python` | now |
| `java OR NOT python` | `java`, or any document without `python` | now |
| `(java OR kotlin) AND test` | parentheses group | now |
| `"inverted index"` | exact phrase | now |
| `"state of the art"` | stopwords keep their place: `state`, any 2 words, `art` | now |
| `java and search` | lowercase `and`/`or`/`not` are words (stopwords) | now |

Priority: `NOT` first, then `AND`, then `OR` and space. Wrong syntax (unclosed `"` or `(`, extra `)`, empty `()`, operator with nothing on one side) is an error shown to the user. Empty queries and stopword-only queries are not errors, they give no results.

Every rule here has a test.

## Decisions

| Date | Decision | Why |
|---|---|---|
| 2026-11-23 | Space between terms means OR | a rare term never empties results, ranking puts best matches first |
| 2026-12-12 | Operators only in uppercase | lets users search the words `and`, `or`, `not` |
| 2026-12-12 | `NOT x` means all documents without `x` | normal boolean logic, `NOT` works alone and after `OR` |
| 2026-12-12 | Wrong query syntax is an error | the user sees the mistake instead of getting different results silently |
| 2026-12-12 | Equal scores are sorted by path | the same query always gives the same order |
| 2026-12-13 | BM25 uses idf = ln(1 + (N - df + 0.5) / (df + 0.5)), k1 = 1.2, b = 0.75 | idf never goes negative, even for words found in most documents |
| 2026-12-13 | Document text is stored in the database | snippets work after a restart without reading the files again |
| 2026-12-13 | Search box uses RichTextFX | a plain TextField has one style, RichTextFX colors `AND`, `OR`, `NOT` and phrases as you type |
| 2026-12-13 | A file is read again only if its size or modification date changed | fast re-indexing without reading every file |
| 2026-12-13 | Clear index deletes the folder list and run history too, after a confirmation | starting over means a clean docseek.db, files on disk are never touched |
