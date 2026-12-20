package org.delcom.ifs25024springbootcodebuddy;

import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.component.page.Meta;
import com.vaadin.flow.server.PWA;
import com.vaadin.flow.theme.lumo.Lumo;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point aplikasi CodeBuddy. {@code DotEnv.load()} wajib dipanggil sebelum Spring start
 * agar placeholder seperti {@code ${DB_HOST}} di application.yaml terisi dari file .env.
 */
@SpringBootApplication
@Meta(name = "description", content = "CodeBuddy: tempel kode, dapatkan review berbasis AI berupa skor dan temuan, lalu simpan riwayatnya.")
@StyleSheet(Lumo.STYLESHEET)
@StyleSheet("styles.css")
@PWA(name = "CodeBuddy", shortName = "CodeBuddy", iconPath = "icons/icon.png")
public class App implements AppShellConfigurator {

    public static void main(String[] args) throws Exception {
        DotEnv.load();
        SpringApplication.run(App.class, args);
    }
}
