package org.anarres.cpp;

import org.apache.commons.io.FileUtils;

import javax.annotation.Nonnull;
import java.io.File;
import java.io.IOException;
import java.io.PrintStream;
import java.util.LinkedList;
import java.util.List;

/**
 * Provides a high-level API for interacting with the C preprocessor (cpp).
 *
 * This class offers a simplified interface for common preprocessing tasks,
 * such as adding include paths, defining macros, and processing source files.
 * It wraps the more complex {@link Preprocessor} class, providing a more
 * user-friendly way to integrate C-style preprocessing into Java applications.
 */
public class PreprocessorAPI {

    private Preprocessor pp;

    private PreprocessorControlListener controlListener;

    private boolean inlineIncludes = true;

    private boolean keepIncludes = false;

    private boolean keepDefines = false;

    private List<String> fileTypes = new LinkedList<String>();

    private File currentFile = null;

    private File fileCurrentlyProcessed = null;

    private PrintStream out = null;

    /**
     * Constructs a new PreprocessorAPI with default settings.
     * No {@link PreprocessorControlListener} is attached initially.
     */
    public PreprocessorAPI() {
        this(null);
    }

    /**
     * Constructs a new PreprocessorAPI with a specified {@link PreprocessorControlListener}.
     *
     * @param controlListener The listener to be notified of preprocessing control events,
     *                        allowing for more fine-grained interaction with the preprocessing
     *                        lifecycle. May be null if no such listener is needed.
     */
    public PreprocessorAPI(PreprocessorControlListener controlListener) {
        this.pp = new Preprocessor();
        this.controlListener = controlListener;
        initDefault();
    }

    private void initDefault() {
        pp.addFeature(Feature.DIGRAPHS);
        pp.addFeature(Feature.TRIGRAPHS);
        pp.addFeature(Feature.LINEMARKERS);
        pp.addFeature(Feature.INCLUDENEXT);
        pp.addFeature(Feature.PRAGMA_ONCE);
        pp.addWarning(Warning.IMPORT);
        // pp.addMacro("__JCPP__");
        pp.getSystemIncludePath().add("/usr/local/include");
        pp.getSystemIncludePath().add("/usr/include");
        pp.getFrameworksPath().add("/System/Library/Frameworks");
        pp.getFrameworksPath().add("/Library/Frameworks");
        pp.getFrameworksPath().add("/Local/Library/Frameworks");

        fileTypes.add("c");
        fileTypes.add("cpp");
        fileTypes.add("h");
        fileTypes.add("hpp");

        pp.setListener(new PreprocessorListener() {
            public void handleWarning(@Nonnull Source source, int line, int column, @Nonnull String msg) throws LexerException {
                System.out.println(source.getName() + ":" + line + ":" + column + ": warning: " + msg);
            }

            public void handleError(@Nonnull Source source, int line, int column, @Nonnull String msg) throws LexerException {
                System.out.println(source.getName() + ":" + line + ":" + column + ": error: " + msg);
            }

            public void handleSourceChange(@Nonnull Source source, @Nonnull SourceChangeEvent event) {
                if (source instanceof FileLexerSource) {
                    currentFile = ((FileLexerSource) source).getFile();
//                    System.out.println("new File: " + currentFile);
                }
            }

            public void handleInclude(@Nonnull String text, boolean next, Source source, Source toInclude) {
                if (keepIncludes) {
                    if (source instanceof FileLexerSource) {
                        if (!inlineIncludes && ((FileLexerSource) source).getFile().equals(fileCurrentlyProcessed)) {
                            if(next){
                                out.println("#include_next " + text);
                            } else {
                                out.println("#include " + text);
                            }
                        }
                    }
                }
            }

            public void handleDefine(Macro m, Source source) {
                if (keepDefines) {
                    if (source instanceof FileLexerSource) {
                        if (((FileLexerSource) source).getFile().equals(fileCurrentlyProcessed)) {
                            out.print("#define " + m.getName());
                            if(m.isFunctionLike()){
                                out.print("(");
                                boolean first = true;
                                for(String arg : m.getArgs()){
                                    if(!first){
                                        out.print(", ");
                                    }
                                    first = false;
                                    if(arg.equals("__VA_ARGS__")) {
                                        out.print("...");
                                    } else {
                                        out.print(arg);
                                    }
                                }
                                out.print(")");
                            }
                            out.print(" ");
                            out.print(m.getText());
//                            System.out.println("def macro: " + m.getName() + ": " + m.getTokens());
                        }
                    }
                }
            }

            public void handleUndefine(Macro m, Source source) {
                if (keepDefines) {
                    if (source instanceof FileLexerSource) {
                        if (((FileLexerSource) source).getFile().equals(fileCurrentlyProcessed)) {
                            out.print("#undef " + m.getName());
                        }
                    }
                }
            }
        });

        if(controlListener != null){
            this.pp.setControlListener(this.controlListener);
        }
    }

    /**
     * Enables debugging features in the preprocessor.
     * This typically involves more verbose output and may enable
     * internal checks. Corresponds to {@link Feature#DEBUG}.
     */
    public void debug() {
        pp.addFeature(Feature.DEBUG);
    }

    /**
     * Adds a directory to the system include path.
     * System include paths are searched for headers included with
     * angle brackets (e.g., {@code #include <stdio.h>}).
     *
     * @param path The file system path to add to the system include list.
     */
    public void addSystemIncludePath(String path) {
        pp.getSystemIncludePath().add(path);
    }

    /**
     * Registers a file extension to be recognized and processed by the preprocessor.
     * Files with this extension will be treated as source files.
     *
     * @param ext - file extension without "."
     */
    public void addFileExtensionToHandle(String ext) {
        this.fileTypes.add(ext);
    }

    /**
     * Removes a file extension from the list of recognized extensions.
     * Files with this extension will no longer be automatically processed.
     *
     * @param ext - file extension without "."
     */
    public void removeFileExtensionToHandle(String ext) {
        this.fileTypes.remove(ext);
    }

    /**
     * Configures whether the content of included header files should be directly
     * expanded into the output stream.
     * If true, the preprocessor will replace {@code #include} directives with the
     * actual content of the specified files. If false, include directives
     * might be kept (see {@link #setKeepIncludes(boolean)}) or simply processed
     * without their content appearing in the main output, depending on other settings.
     *
     * @param inlineIncludes {@code true} to inline included file content, {@code false} otherwise.
     */
    public void setInlineIncludes(boolean inlineIncludes) {
        this.inlineIncludes = inlineIncludes;
    }

    /**
     * Configures whether {@code #include} directives should be preserved in the output.
     *
     * If set to {@code true}, {@code #include} directives are written to the output,
     * although the preprocessor will still attempt to locate and process these files
     * (e.g., for macro definitions). For includes to be kept, {@link #setInlineIncludes(boolean)}
     * should typically be set to {@code false}.
     * If set to {@code false}, {@code #include} directives are generally consumed by the
     * preprocessor and not written to the output.
     *
     * @param keepIncludes {@code true} to keep {@code #include} directives in the output,
     *                     {@code false} to remove them after processing.
     */
    public void setKeepIncludes(boolean keepIncludes) {
        this.keepIncludes = keepIncludes;
    }

    /**
     * Configures whether {@code #define} and {@code #undef} directives should be preserved in the output.
     *
     * If set to {@code true}, these directives are written to the output. Macros defined
     * via {@code #define} are still processed and available for expansion elsewhere,
     * regardless of this setting.
     * If set to {@code false}, these directives are not written to the output.
     *
     * @param keepDefines {@code true} to keep definition directives in the output,
     *                    {@code false} otherwise.
     */
    public void setKeepDefines(boolean keepDefines) {
        this.keepDefines = keepDefines;
    }

    /**
     * Defines an object-like macro with the given name and an implicit value of "1".
     * This is equivalent to {@code #define name 1}.
     * Occurrences of the macro name in the source will be replaced by "1".
     * If a {@link LexerException} occurs during macro definition,
     * its stack trace is printed to standard error.
     *
     * @param name The name of the macro to define.
     */
    public void addMacro(String name) {
        try {
            pp.addMacro(name);
        } catch (LexerException e) {
            e.printStackTrace();
        }
    }

    /**
     * Defines an object-like macro with the given name and value.
     * This is equivalent to {@code #define name value}.
     * Occurrences of the macro name in the source will be replaced by the specified value.
     * If a {@link LexerException} occurs during macro definition,
     * its stack trace is printed to standard error.
     *
     * @param name The name of the macro to define.
     * @param value The value to associate with the macro.
     */
    public void addMacro(String name, String value) {
        try {
            pp.addMacro(name, value);
        } catch (LexerException e) {
            e.printStackTrace();
        }
    }

    /**
     * Removes (undefines) a macro.
     * This is equivalent to {@code #undef name}.
     * After calling this method, the preprocessor will no longer recognize
     * the specified name as a macro.
     *
     * @param name The name of the macro to remove.
     */
    public void removeMacro(String name) {
        pp.getMacros().remove(name);
    }

    /**
     * Preprocesses one or more source files and writes the output to a target directory.
     *
     * If {@code src} is a single file, it is preprocessed. If {@code src} is a directory,
     * this method recursively scans for files matching the registered file extensions
     * (see {@link #addFileExtensionToHandle(String)}) and preprocesses each one.
     *
     * The output directory structure under {@code targetDir} mirrors the input structure
     * from {@code src}. For example, if a source file is located at
     * {@code src/path/to/file.c}, its preprocessed output will be written to
     * {@code targetDir/path/to/file.c}.
     *
     * Files within the {@code src} directory (or the {@code src} file itself if it's not
     * a directory) that do not have one of the registered file extensions are copied
     * verbatim to the corresponding location in {@code targetDir}.
     *
     * The behavior of include directives (e.g., {@code #include "header.h"}) is controlled
     * by {@link #setInlineIncludes(boolean)} and {@link #setKeepIncludes(boolean)}.
     * Note: An {@link IllegalStateException} will be thrown if both
     * {@code inlineIncludes} and {@code keepIncludes} are set to {@code true} simultaneously,
     * as these settings are mutually exclusive.
     *
     * During preprocessing, tokens are read from the source. Line marker tokens ({@link Token#P_LINE})
     * are not written to the output. Other tokens are written to the output stream if
     * {@link #inlineIncludes} is {@code true}, or if the token originates directly from the
     * file currently being processed (i.e., not from an included file when {@code inlineIncludes}
     * is {@code false}).
     *
     * In case of I/O errors or exceptions during the tokenization phase, error messages
     * including the chain of source files being processed are printed to standard error,
     * and stack traces are also printed.
     *
     * @param src The source file, or root directory containing source files to be preprocessed.
     *            If a directory, it will be scanned recursively.
     * @param targetDir The root directory where the preprocessed output (and any copied
     *                  non-source files) will be written. The directory structure from
     *                  {@code src} will be replicated under this directory.
     * @throws IllegalStateException if both {@link #setInlineIncludes(boolean)} and
     *                               {@link #setKeepIncludes(boolean)} are concurrently true.
     */
    public void preprocess(File src, File targetDir) {

        if (this.inlineIncludes && this.keepIncludes) {
            throw new IllegalStateException("includeHeaders and keepIncludes should not be set at the same time");
        }

        List<File> files = new LinkedList<File>();
        List<File> filesNotProcessed = new LinkedList<File>();
        getFilesToProcess(src, files, filesNotProcessed);

        for (File f : filesNotProcessed) {
            try {
                String sourcePath = f.getCanonicalPath();
                String relativePath = sourcePath.substring(src.getCanonicalPath().length());
                File target;
                if (relativePath.length() == 0) {
                    target = new File(targetDir, f.getName());
                } else {
                    target = new File(targetDir, relativePath);
                }
                target.getParentFile().mkdirs();

                if(target.exists()){
                    target.delete();
                }

                FileUtils.copyFile(f, target);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        for (File f : files) {

            this.fileCurrentlyProcessed = f;
            if(this.controlListener != null){
                this.controlListener.setFileCurrentlyProcessed(f);
            }

            try {
                pp.addInput(f);

                String sourcePath = f.getCanonicalPath();
                String relativePath = sourcePath.substring(src.getCanonicalPath().length());
                File target;
                if (relativePath.length() == 0) {
                    target = new File(targetDir, f.getName());
                } else {
                    target = new File(targetDir, relativePath);
                }

                target.getParentFile().mkdirs();

                out = new PrintStream(target);

                try {
                    for (; ; ) {
                        Token tok = pp.token();
                        if (tok == null)
                            break;
                        if (tok.getType() == Token.EOF)
                            break;
                        if (tok.getType() != Token.P_LINE) {
                            if (this.inlineIncludes || f.equals(this.currentFile)) {
                                out.print(tok.getText());
                            }
                        }
                    }
                } catch (Exception e) {
                    StringBuilder buf = new StringBuilder("Preprocessor failed:\n");
                    Source s = pp.getSource();
                    while (s != null) {
                        buf.append(" -> ").append(s).append("\n");
                        s = s.getParent();
                    }
                    System.err.println(buf.toString());
                    e.printStackTrace();
                }

                out.flush();
                out.close();

            } catch (IOException e) {
                e.printStackTrace();
            }
        }

    }

    private void getFilesToProcess(File f, List<File> filesToProcess, List<File> otherFiles) {
        if (f.isDirectory()) {
            for (File file : f.listFiles()) {
                getFilesToProcess(file, filesToProcess, otherFiles);
            }
        } else if (f.isFile()) {
            boolean process = false;
            for (String ext : this.fileTypes) {
                if (f.getName().endsWith("." + ext)) {
                    filesToProcess.add(f);
                    process = true;
                    break;
                }
            }
            if(!process){
                otherFiles.add(f);
            }
        }
    }
}
