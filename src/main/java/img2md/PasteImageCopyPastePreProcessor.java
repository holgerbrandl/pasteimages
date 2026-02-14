package img2md;

import com.intellij.codeInsight.editorActions.CopyPastePreProcessor;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.editor.RawText;
import com.intellij.openapi.fileTypes.FileType;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiFile;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

public class PasteImageCopyPastePreProcessor implements CopyPastePreProcessor {
    private static final Logger LOG = Logger.getInstance("img2md.CopyPastePreProcessor");

    @Override
    public @Nullable String preprocessOnCopy(
            @NotNull PsiFile file,
            int @NotNull [] startOffsets,
            int @NotNull [] endOffsets,
            @NotNull String text
    ) {
        return text;
    }

    @Override
    public @Nullable String preprocessOnPaste(
            Project project,
            PsiFile file,
            Editor editor,
            String text,
            RawText rawText
    ) {
        if (project == null || file == null || editor == null) {
            return text;
        }

        if (!isMarkdownFile(file.getVirtualFile())) {
            return text;
        }

        ImageWithInfo imageFromClipboard = ImageUtils.getImageFromClipboard();
        if (imageFromClipboard == null || imageFromClipboard.image == null) {
            return text;
        }

        LOG.debug("preprocessOnPaste: handling image paste for " + file.getName());
        PasteImageFromClipboard action = new PasteImageFromClipboard();
        boolean handled = action.perform(project, editor);
        return handled ? "" : text;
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
