package img2md;

import com.intellij.ide.PasteProvider;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.actionSystem.DataContext;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.editor.ex.EditorEx;
import com.intellij.openapi.fileEditor.FileDocumentManager;
import com.intellij.openapi.fileTypes.FileType;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * PasteProvider implementation for pasting images into Markdown files.
 * This is the recommended approach for custom paste handling in IntelliJ 2024+.
 */
public class MarkdownImagePasteProvider implements PasteProvider {
    private static final Logger LOG = Logger.getInstance("img2md.PasteProvider");

    static {
        LOG.info("MarkdownImagePasteProvider class loaded");
    }

    @Override
    public @NotNull ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.BGT;
    }

    @Override
    public boolean isPastePossible(@NotNull DataContext dataContext) {
        LOG.info("isPastePossible called");
        return isPasteEnabled(dataContext);
    }

    @Override
    public boolean isPasteEnabled(@NotNull DataContext dataContext) {
        Editor editor = CommonDataKeys.EDITOR.getData(dataContext);
        if (editor == null) {
            return false;
        }

        VirtualFile virtualFile = getVirtualFile(editor);
        if (!isMarkdownFile(virtualFile)) {
            return false;
        }

        ImageWithInfo imageFromClipboard = ImageUtils.getImageFromClipboard();
        boolean hasImage = imageFromClipboard != null && imageFromClipboard.image != null;
        LOG.info("isPasteEnabled: isMarkdown=true, hasImage=" + hasImage);
        return hasImage;
    }

    @Override
    public void performPaste(@NotNull DataContext dataContext) {
        LOG.info("performPaste called");

        Editor editor = CommonDataKeys.EDITOR.getData(dataContext);
        Project project = CommonDataKeys.PROJECT.getData(dataContext);

        if (editor == null || project == null) {
            LOG.info("performPaste: editor or project is null");
            return;
        }

        VirtualFile virtualFile = getVirtualFile(editor);
        if (!isMarkdownFile(virtualFile)) {
            LOG.info("performPaste: not a markdown file");
            return;
        }

        ImageWithInfo imageFromClipboard = ImageUtils.getImageFromClipboard();
        if (imageFromClipboard == null || imageFromClipboard.image == null) {
            LOG.info("performPaste: no image in clipboard");
            return;
        }

        LOG.info("performPaste: invoking PasteImageFromClipboard.perform");
        PasteImageFromClipboard action = new PasteImageFromClipboard();
        action.perform(project, editor);
    }

    @Nullable
    private static VirtualFile getVirtualFile(@NotNull Editor editor) {
        if (editor instanceof EditorEx) {
            VirtualFile vf = ((EditorEx) editor).getVirtualFile();
            if (vf != null) return vf;
        }
        return FileDocumentManager.getInstance().getFile(editor.getDocument());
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
