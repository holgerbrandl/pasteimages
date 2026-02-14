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

import com.intellij.openapi.actionSystem.DataContext;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.editor.Caret;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.editor.actionSystem.EditorActionHandler;
import com.intellij.openapi.fileEditor.FileDocumentManager;
import com.intellij.openapi.editor.ex.EditorEx;
import com.intellij.openapi.fileTypes.FileType;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

public class PasteImageHandler extends EditorActionHandler {
    private static final Logger LOG = Logger.getInstance("img2md.PasteHandler");
    private final EditorActionHandler myOriginalHandler;

    public PasteImageHandler(EditorActionHandler originalAction) {
        myOriginalHandler = originalAction;
        LOG.debug("PasteImageHandler created, wrapping: " + (originalAction != null ? originalAction.getClass().getSimpleName() : "null"));
    }

    @Override
    protected boolean isEnabledForCaret(@NotNull Editor editor, @NotNull Caret caret, DataContext dataContext) {
        LOG.debug("isEnabledForCaret called");
        return true;
    }

    @Override
    public boolean runForAllCarets() {
        return false;
    }

    @Override
    protected void doExecute(@NotNull Editor editor, @Nullable Caret caret, DataContext dataContext) {
        VirtualFile virtualFile = null;
        if (editor instanceof EditorEx) {
            virtualFile = ((EditorEx) editor).getVirtualFile();
        }
        if (virtualFile == null) {
            virtualFile = FileDocumentManager.getInstance().getFile(editor.getDocument());
        }

        boolean isMarkdown = isMarkdownFile(virtualFile);
        LOG.debug("doExecute: file=" + (virtualFile != null ? virtualFile.getName() : "null") + ", isMarkdown=" + isMarkdown);

        if (isMarkdown) {
            ImageWithInfo imageFromClipboard = ImageUtils.getImageFromClipboard();
            if (imageFromClipboard != null && imageFromClipboard.image != null) {
                LOG.info("Image paste detected in: " + virtualFile.getName());
                Project project = dataContext != null ? CommonDataKeys.PROJECT.getData(dataContext) : null;
                if (project != null) {
                    PasteImageFromClipboard action = new PasteImageFromClipboard();
                    action.perform(project, editor);
                    return;
                }
            }
        }

        LOG.debug("doExecute: delegating to originalHandler");
        if (myOriginalHandler != null) {
            myOriginalHandler.execute(editor, caret, dataContext);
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
