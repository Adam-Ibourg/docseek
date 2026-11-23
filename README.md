# DocSeek

A desktop search engine for the documents on your computer, built with JavaFX. 

Course project for java and software engineering modules.

## Team

| Name | GitHub |
|---|---|
| Adam Ibourg | [@Adam-Ibourg](https://github.com/Adam-Ibourg/) |
| Youssef Benhammouda | [@Youssefbenhammouda](https://github.com/Youssefbenhammouda) |



## What it does

You pick some folders, DocSeek crawls them and indexes the text, Markdown, HTML and Java files inside. Then you can search them like a real search engine, with boolean operators, phrase queries and ranked results. An autocomplete box suggests queries while you type, results show highlighted snippets and you can open any file in its default app.

There is also an "explain" view that shows how each score was computed, so you can see why a document ranks where it does.

## Features

**Crawling and indexing**
- Folder crawler with file type filters
- Incremental re-indexing, only changed files are indexed again
- Tokenizer with lowercasing, stop words and a Porter stemmer
- Inverted index that keeps term positions

**Search**
- Boolean queries with `AND`, `OR`, `NOT`
- Phrase queries, for example `"inverted index"`
- Ranking with TF-IDF and BM25
- Explain score panel

**UI**
- Autocomplete from a sorted term list using binary search, weighted by term frequency
- Highlighted snippets in results
- Open a result in the default application

## Docs

Glossary, query syntax and decisions are in [docs/reference.md](docs/reference.md).

## Project coordinates

Maven project, Java 17.

| | |
|---|---|
| groupId | `docseek` |
| artifactId | `docseek` |
| Base package | `docseek` |

The groupId is the project name and not a member's GitHub account, so the code belongs to the whole team. We don't publish to Maven Central, installers go to GitHub Releases, so there is no domain to prove.

## Database

DocSeek uses an embedded SQLite database.

- Tables for documents (path, size, last modified), terms and postings (term, document, positions)
- On re-index, file dates are compared with the database so only changed documents get updated
- Index statistics screen (number of documents, number of terms, average document length) computed with SQL
- DAO layer over JDBC, each indexing batch runs in its own transaction

## Testing (TDD)

We write the tests first for:

- **Tokenizer and stemmer**, using the Porter algorithm reference examples
- **Index**, on a tiny corpus of 3 documents with expected postings lists
- **Ranking**, with TF-IDF and BM25 scores computed by hand for a known query
- **Autocomplete**, covering prefixes, empty prefix, no match and ordering by weight
- **Acceptance scenarios**, index a folder of course notes, run a phrase query, edit a file and check the results update

## CI/CD (Jenkins)

Jenkins LTS runs on a team member's machine, started with one `docker run` command. It's a multibranch pipeline that polls GitHub every minute (or gets a webhook), so every push goes through the full pipeline.

Pipeline stages:

1. Build
2. Unit tests
3. Integration tests (SQLite)
4. Quality (Checkstyle, SpotBugs)
5. Search quality check, runs 20 test queries on a sample corpus and checks the expected document is in the top 3
6. Package
7. Deploy (only on `main`), uploads the installer to the `latest` pre-release

Installers are archived by Jenkins, and for tagged versions they get attached to the GitHub Release.
