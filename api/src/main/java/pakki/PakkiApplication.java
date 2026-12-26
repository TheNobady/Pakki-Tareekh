package pakki;

import com.google.ortools.Loader;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class PakkiApplication {

    static {
        // OR-Tools is C++ code. Load it once, before any model is built.
        Loader.loadNativeLibraries();
    }

    public static void main(String[] args) {
        SpringApplication.run(PakkiApplication.class, args);
    }
}
