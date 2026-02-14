package img2md;

import com.intellij.openapi.actionSystem.*;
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
 * Custom paste action that intercepts Ctrl+V / Cmd+V for Markdown files
 * when an image is present in the clipboard.
 */
public class MarkdownPasteAction extends AnAction {
    private static final Logger LOG = Logger.getInstance("img2md.MarkdownPasteAction");

    static {
        LOG.info("MarkdownPasteAction class loaded");
    }

    @Override
    public @NotNull ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.BGT;
    }

    @Override
    public void update(@NotNull AnActionEvent e) {
        // This action should only be visible/enabled when:
        // 1. We're in a Markdown file
        // 2. There's an image in the clipboard
        Editor editor = e.getData(CommonDataKeys.EDITOR);
        if (editor == null) {
            e.getPresentation().setEnabledAndVisible(false);
            return;
        }

        VirtualFile virtualFile = getVirtualFile(editor);
        if (!isMarkdownFile(virtualFile)) {
            e.getPresentation().setEnabledAndVisible(false);
            return;
        }

        ImageWithInfo imageFromClipboard = ImageUtils.getImageFromClipboard();
        boolean hasImage = imageFromClipboard != null && imageFromClipboard.image != null;

        LOG.info("update: isMarkdown=true, hasImage=" + hasImage);
        e.getPresentation().setEnabledAndVisible(hasImage);
    }

    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        LOG.info("MarkdownPasteAction.actionPerformed called");

        Project project = e.getProject();
        Editor editor = e.getData(CommonDataKeys.EDITOR);

        if (project == null || editor == null) {
            LOG.info("actionPerformed: project or editor is null, delegating to default paste");
            delegateToDefaultPaste(e);
            return;
        }

        VirtualFile virtualFile = getVirtualFile(editor);
        if (!isMarkdownFile(virtualFile)) {
            LOG.info("actionPerformed: not a markdown file, delegating to default paste");
            delegateToDefaultPaste(e);
            return;
        }

        ImageWithInfo imageFromClipboard = ImageUtils.getImageFromClipboard();
        if (imageFromClipboard == null || imageFromClipboard.image == null) {
            LOG.info("actionPerformed: no image in clipboard, delegating to default paste");
            delegateToDefaultPaste(e);
            return;
        }

        LOG.info("actionPerformed: handling image paste");
        PasteImageFromClipboard action = new PasteImageFromClipboard();
        action.perform(project, editor);
    }

    private void delegateToDefaultPaste(@NotNull AnActionEvent e) {
        AnAction defaultPaste = ActionManager.getInstance().getAction(IdeActions.ACTION_EDITOR_PASTE);
        if (defaultPaste != null && defaultPaste != this) {
            LOG.info("Delegating to default paste action: " + defaultPaste.getClass().getName());
            defaultPaste.actionPerformed(e);
        }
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
