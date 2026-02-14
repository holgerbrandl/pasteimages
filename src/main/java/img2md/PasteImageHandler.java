/*
 * Copyright (c) 2015-2017 Vladimir Schneider <vladimir.schneider@gmail.com>
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * Redistributions of source code must retain the above copyright notice, this
 * list of conditions and the following disclaimer.
 *
 * Redistributions in binary form must reproduce the above copyright notice,
 * this list of conditions and the following disclaimer in the documentation
 * and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE
 * FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL
 * DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR
 * SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER
 * CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY,
 * OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE
 * OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 *
 */
package img2md;

import com.intellij.openapi.actionSystem.*;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.editor.Caret;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.editor.actionSystem.EditorActionHandler;
import com.intellij.openapi.fileEditor.FileDocumentManager;
import com.intellij.openapi.editor.ex.EditorEx;
import com.intellij.openapi.fileTypes.FileType;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.awt.*;
import java.util.Locale;

public class PasteImageHandler extends EditorActionHandler {
    private static final Logger LOG = Logger.getInstance("img2md.PasteHandler");
    private final EditorActionHandler myOriginalHandler;

    static {
        LOG.info("PasteImageHandler class loaded");
    }

    public PasteImageHandler(EditorActionHandler originalAction) {
        myOriginalHandler = originalAction;
        LOG.info("PasteImageHandler constructor called, originalAction=" + (originalAction != null ? originalAction.getClass().getName() : "null"));
    }

    @Override
    protected boolean isEnabledForCaret(@NotNull Editor editor, @NotNull Caret caret, DataContext dataContext) {
        LOG.info("isEnabledForCaret called");
        // Always return true to ensure this handler is considered
        // We'll do the actual check in doExecute
        return true;
    }

    @Override
    public boolean runForAllCarets() {
        return false; // Paste should only run once, not for each caret
    }

    private AnActionEvent createAnEvent(AnAction action, @NotNull DataContext context) {
        Presentation presentation = action.getTemplatePresentation().clone();
        return new AnActionEvent(null, context, ActionPlaces.UNKNOWN, presentation, ActionManager.getInstance(), 0);
    }

    @Override
    public void execute(@NotNull Editor editor, @Nullable DataContext dataContext) {
        LOG.info("PasteImageHandler.execute called");
        super.execute(editor, dataContext);
    }
    //    @Override
//    public void execute(Editor editor, DataContext dataContext, Producer<Transferable> producer) {
//        Caret caret = editor.getCaretModel().getPrimaryCaret();
//        doExecute(editor, caret, dataContext);
//    }


    @Override
    protected void doExecute(@NotNull Editor editor, @Nullable Caret caret, DataContext dataContext) {
        LOG.info("doExecute called");

        VirtualFile virtualFile = null;
        if (editor instanceof EditorEx) {
            virtualFile = ((EditorEx) editor).getVirtualFile();
        }
        if (virtualFile == null) {
            virtualFile = FileDocumentManager.getInstance().getFile(editor.getDocument());
        }

        LOG.info("doExecute: virtualFile=" + (virtualFile != null ? virtualFile.getName() : "null"));

        boolean isMarkdown = isMarkdownFile(virtualFile);
        LOG.info("doExecute: isMarkdown=" + isMarkdown);

        if (isMarkdown) {
            ImageWithInfo imageFromClipboard = ImageUtils.getImageFromClipboard();
            LOG.info("doExecute: imageFromClipboard=" + (imageFromClipboard != null ? "present" : "null"));
            if (imageFromClipboard != null && imageFromClipboard.image != null) {
                LOG.info("doExecute: handling image paste");
                PasteImageFromClipboard action = new PasteImageFromClipboard();
                DataContext safeContext = dataContext != null ? dataContext : DataContext.EMPTY_CONTEXT;
                AnActionEvent event = createAnEvent(action, safeContext);
                action.actionPerformed(event);
                return;
            }
        }

        LOG.info("doExecute: delegating to originalHandler");
        if (myOriginalHandler != null) {
            myOriginalHandler.execute(editor, null, dataContext);
        }
    }

    private static boolean isMarkdownFile(@Nullable VirtualFile virtualFile) {
        if (virtualFile == null) {
            return false;
        }

        FileType fileType = virtualFile.getFileType();
        String typeName = fileType.getName();
        if ("Markdown".equalsIgnoreCase(typeName) || "MDX".equalsIgnoreCase(typeName)) {
            return true;
        }

        String extension = virtualFile.getExtension();
        if (extension == null) {
            return false;
        }
        String ext = extension.toLowerCase(Locale.ROOT);
        return "md".equals(ext) || "markdown".equals(ext) || "mdx".equals(ext) || "rmd".equals(ext);
    }
}
