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
        LOG.info("PasteImageStartupActivity.execute called for project: " + project.getName());

        try {
            logHandlerChain();
            installHandlerIfNeeded();
        } catch (Exception e) {
            LOG.error("Error in PasteImageStartupActivity", e);
        }

        return Unit.INSTANCE;
    }

    private void logHandlerChain() {
        ActionManager actionManager = ActionManager.getInstance();
        AnAction pasteAction = actionManager.getAction(IdeActions.ACTION_EDITOR_PASTE);

        if (pasteAction == null) {
            LOG.info("EditorPaste action is null");
            return;
        }

        LOG.info("EditorPaste action class: " + pasteAction.getClass().getName());

        if (pasteAction instanceof EditorAction) {
            EditorAction editorAction = (EditorAction) pasteAction;
            EditorActionHandler handler = editorAction.getHandler();
            LOG.info("EditorPaste handler: " + handler.getClass().getName());

            // Log handler chain
            StringBuilder chain = new StringBuilder();
            chain.append("Handler chain: ");
            EditorActionHandler current = handler;
            int depth = 0;
            while (current != null && depth < 10) {
                chain.append(current.getClass().getName());

                // Check if our handler is in the chain
                if (current instanceof PasteImageHandler) {
                    chain.append(" [OUR HANDLER]");
                }

                // Try to get the wrapped handler using reflection
                try {
                    java.lang.reflect.Field field = findField(current.getClass(), "myOriginalHandler");
                    if (field == null) {
                        field = findField(current.getClass(), "myDelegate");
                    }
                    if (field == null) {
                        field = findField(current.getClass(), "myHandler");
                    }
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
                    LOG.info("Could not inspect handler chain: " + e.getMessage());
                    break;
                }
            }
            LOG.info(chain.toString());
        }
    }

    private synchronized void installHandlerIfNeeded() {
        if (handlerInstalled) {
            LOG.info("Handler already installed, skipping");
            return;
        }

        try {
            EditorActionManager editorActionManager = EditorActionManager.getInstance();
            EditorActionHandler currentHandler = editorActionManager.getActionHandler(IdeActions.ACTION_EDITOR_PASTE);

            LOG.info("Current EditorPaste handler from EditorActionManager: " +
                    (currentHandler != null ? currentHandler.getClass().getName() : "null"));

            // Check if our handler is already installed
            if (currentHandler instanceof PasteImageHandler) {
                LOG.info("PasteImageHandler is already the current handler");
                handlerInstalled = true;
                return;
            }

            // Check if our handler is in the chain
            boolean foundOurHandler = isOurHandlerInChain(currentHandler);
            if (foundOurHandler) {
                LOG.info("PasteImageHandler found in handler chain");
                handlerInstalled = true;
                return;
            }

            // Install our handler by wrapping the current one
            LOG.info("Installing PasteImageHandler by wrapping current handler");
            PasteImageHandler ourHandler = new PasteImageHandler(currentHandler);
            editorActionManager.setActionHandler(IdeActions.ACTION_EDITOR_PASTE, ourHandler);
            handlerInstalled = true;
            LOG.info("PasteImageHandler installed successfully");

            // Log new chain
            logHandlerChain();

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
