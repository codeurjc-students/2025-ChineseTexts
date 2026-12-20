# Thesis

Bachelor's thesis (Trabajo Fin de Grado) that documents ChineseReads: *ChineseReads: una aplicación web para facilitar el aprendizaje del chino mandarín*. It is written in Spanish.

| | |
|---|---|
| **Compiled document** | [`memoria.pdf`](memoria.pdf) (106 pages) |
| **LaTeX source** | [`latex/`](latex) — main file `tfg.tex` |
| **Demo video** | https://youtu.be/cX0qyS_PWp0 |
| **Author** | José Víctor García Llorente |
| **Supervisor** | Michel Maes Bermejo |
| **License** | [Creative Commons BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/deed.es) |

The document was written with the [LaTeX template for bachelor's theses](https://github.com/codeurjc-students/tfg-template) of the ETSII (Universidad Rey Juan Carlos).

## Structure of the source

```
latex/
  tfg.tex               main file: cover, abstract, indexes and the order of the chapters
  bibliografia.bib      bibliography
  IEEEtran.bst          bibliography style in use (hispa.bst is the template's alternative)
  config/               packages, macros, cover and license page (from the template)
  pages/                one file per chapter, plus pages/appendixes/ for the annexes
  img/                  figures: screenshots (PNG) and diagrams (PDF)
```

## Compiling the thesis

`memoria.pdf` is the result of compiling `latex/` as it is. There are two ways to compile it again.

### Option 1: Overleaf (nothing to install)

1. Compress the `latex` folder into a `.zip` file.
2. In [Overleaf](https://www.overleaf.com), choose **New Project → Upload Project** and upload the file.
3. Check that the compiler is **pdfLaTeX** and the main document is `tfg.tex` (Menu → Settings), and press **Recompile**.

This is how `memoria.pdf` was produced.

### Option 2: locally

**Requirements**

- A TeX distribution with `pdflatex`, `bibtex` and `latexmk`: [TeX Live](https://tug.org/texlive/) on Linux and Windows or [MacTeX](https://tug.org/mactex/) on macOS. The full installation includes every package the document needs.
- [Ghostscript](https://www.ghostscript.com), which LaTeX uses to convert the license logo (`config/cc/by-sa.eps`) to PDF. MacTeX already includes it; on Debian or Ubuntu it is the `ghostscript` package.

**Compile**

```bash
cd docs/thesis/latex
latexmk -pdf tfg.tex
```

`latexmk` runs `pdflatex` and `bibtex` as many times as needed (the indexes and the cross-references need several passes) and writes the result to `tfg.pdf`.

Without `latexmk`, the equivalent sequence is:

```bash
pdflatex tfg.tex
bibtex tfg
pdflatex tfg.tex
pdflatex tfg.tex
pdflatex tfg.tex
```

**macOS without Ghostscript**

If Ghostscript is not installed, the compilation stops with `Required program gs not found`. On macOS the logo can be converted once with a tool that comes with the system, and then the document compiles normally:

```bash
cd docs/thesis/latex
pstopdf config/cc/by-sa.eps -o config/cc/by-sa-eps-converted-to.pdf > /dev/null
latexmk -pdf tfg.tex
```

**Minimal TeX installations**

A minimal distribution such as [TinyTeX](https://yihui.org/tinytex/) does not include all the packages. These are the ones that had to be added to it:

```bash
tlmgr install latexmk setspace paralist enumitem minitoc listings algorithms fancyhdr \
    multirow quotchap lipsum caption todonotes placeins grfext bookman ec cm-super \
    babel-spanish hyphen-spanish
```

**Cleaning up**

The files that the compilation creates are ignored by Git (see [`.gitignore`](.gitignore)), so they are never committed. To delete them all:

```bash
cd docs/thesis/latex
git clean -fX .          # removes only the files ignored by Git: tfg.pdf and the auxiliary files
```
