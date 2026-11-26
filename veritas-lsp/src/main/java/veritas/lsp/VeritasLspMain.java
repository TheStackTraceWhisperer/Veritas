package veritas.lsp;

import org.eclipse.lsp4j.jsonrpc.Launcher;
import org.eclipse.lsp4j.launch.LSPLauncher;
import org.eclipse.lsp4j.services.LanguageClient;

import java.util.concurrent.ExecutionException;

/**
 * Stdio JSON-RPC entry point for launching {@link VeritasLanguageServer} from an IDE (IntelliJ LSP4IJ / VS Code).
 */
public final class VeritasLspMain {

    private VeritasLspMain() {
    }

    public static void main(String[] arguments) throws ExecutionException, InterruptedException {
        VeritasLanguageServer server = new VeritasLanguageServer(System::exit);
        Launcher<LanguageClient> launcher = LSPLauncher.createServerLauncher(server, System.in, System.out);
        server.connect(launcher.getRemoteProxy());
        launcher.startListening().get();
    }
}
