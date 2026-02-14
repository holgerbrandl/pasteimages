package img2md;

import com.intellij.openapi.actionSystem.ActionManager;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.IdeActions;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.editor.actionSystem.EditorAction;
import com.intellij.openapi.editor.actionSystem.EditorActionHandler;
import com.intellij.openapi.editor.actionSystem.EditorActionManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.startup.ProjectActivity;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Startup activity to log paste handler chain for debugging
 * and to explicitly register our paste handler.
 */
public class PasteImageStartupActivity implements ProjectActivity {
    private static final Logger LOG = Logger.getInstance("img2md.StartupActivity");
    private static volatile boolean handlerInstalled = false;

    @Nullable
    @Override
    public Object execute(@NotNull Project project, @NotNull Continuation<? super Unit> continuation) {
        try {
            installHandlerIfNeeded();
        } catch (Exception e) {
            LOG.error("Error in PasteImageStartupActivity", e);
        }
        return Unit.INSTANCE;
    }

    private void logHandlerChain() {
        ActionManager actionManager = ActionManager.getInstance();
        AnAction pasteAction = actionManager.getAction(IdeActions.ACTION_EDITOR_PASTE);

        if (pasteAction == null || !(pasteAction instanceof EditorAction)) {
            return;
        }

        EditorAction editorAction = (EditorAction) pasteAction;
        EditorActionHandler handler = editorAction.getHandler();

        StringBuilder chain = new StringBuilder("Handler chain: ");
        EditorActionHandler current = handler;
        int depth = 0;
        while (current != null && depth < 10) {
            chain.append(current.getClass().getSimpleName());
            if (current instanceof PasteImageHandler) {
                chain.append("[*]");
            }

            try {
                java.lang.reflect.Field field = findField(current.getClass(), "myOriginalHandler");
                if (field == null) field = findField(current.getClass(), "myDelegate");
                if (field == null) field = findField(current.getClass(), "myHandler");
                if (field != null) {
                    field.setAccessible(true);
                    Object next = field.get(current);
                    if (next instanceof EditorActionHandler) {
                        current = (EditorActionHandler) next;
                        chain.append(" -> ");
                        depth++;
                    } else {
                        break;
                    }
                } else {
                    break;
                }
            } catch (Exception e) {
                break;
            }
        }
        LOG.debug(chain.toString());
    }

    private synchronized void installHandlerIfNeeded() {
        if (handlerInstalled) {
            return;
        }

        try {
            EditorActionManager editorActionManager = EditorActionManager.getInstance();
            EditorActionHandler currentHandler = editorActionManager.getActionHandler(IdeActions.ACTION_EDITOR_PASTE);

            if (currentHandler instanceof PasteImageHandler || isOurHandlerInChain(currentHandler)) {
                handlerInstalled = true;
                LOG.debug("PasteImageHandler already in chain");
                return;
            }

            PasteImageHandler ourHandler = new PasteImageHandler(currentHandler);
            editorActionManager.setActionHandler(IdeActions.ACTION_EDITOR_PASTE, ourHandler);
            handlerInstalled = true;
            LOG.info("PasteImageHandler installed");
            LOG.debug("Wrapped: " + (currentHandler != null ? currentHandler.getClass().getSimpleName() : "null"));

        } catch (Exception e) {
            LOG.error("Failed to install PasteImageHandler", e);
        }
    }

    private boolean isOurHandlerInChain(EditorActionHandler handler) {
        EditorActionHandler current = handler;
        int depth = 0;
        while (current != null && depth < 10) {
            if (current instanceof PasteImageHandler) {
                return true;
            }
            try {
                java.lang.reflect.Field field = findField(current.getClass(), "myOriginalHandler");
                if (field == null) {
                    field = findField(current.getClass(), "myDelegate");
                }
                if (field != null) {
                    field.setAccessible(true);
                    Object next = field.get(current);
                    if (next instanceof EditorActionHandler) {
                        current = (EditorActionHandler) next;
                        depth++;
                    } else {
                        break;
                    }
                } else {
                    break;
                }
            } catch (Exception e) {
                break;
            }
        }
        return false;
    }

    private static java.lang.reflect.Field findField(Class<?> clazz, String name) {
        Class<?> current = clazz;
        while (current != null) {
            try {
                return current.getDeclaredField(name);
            } catch (NoSuchFieldException e) {
                current = current.getSuperclass();
            }
        }
        return null;
    }
}
