import java.util.*;
import org.junit.runner.*;
import org.junit.runner.notification.*;

/** Executa classes JUnit 4 e imprime uma linha por teste: STATUS | Classe.metodo | mensagem. */
public class RelatorioRunner {
    public static void main(String[] args) throws Exception {
        Class<?>[] classes = new Class<?>[args.length];
        for (int i = 0; i < args.length; i++) classes[i] = Class.forName(args[i]);

        final Map<String, String> falhas = new HashMap<>();
        JUnitCore core = new JUnitCore();
        core.addListener(new RunListener() {
            @Override public void testFailure(Failure f) {
                String m = String.valueOf(f.getMessage()).replace('\n', ' ').replace('\r', ' ');
                falhas.put(f.getDescription().getDisplayName(), f.getException().getClass().getSimpleName() + ": " + m);
            }
            @Override public void testFinished(Description d) {
                String nome = d.getClassName() + "." + d.getMethodName();
                String f = falhas.get(d.getDisplayName());
                System.out.println((f == null ? "PASSOU" : "FALHOU") + " | " + nome + (f == null ? "" : " | " + f));
            }
        });
        Result r = core.run(classes);
        System.out.println("TOTAL: " + r.getRunCount() + " | PASSARAM: " + (r.getRunCount() - r.getFailureCount())
                + " | FALHARAM: " + r.getFailureCount());
        System.exit(r.wasSuccessful() ? 0 : 1);
    }
}
