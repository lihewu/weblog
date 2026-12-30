package com.lihewu.weblogweb;

import org.junit.jupiter.api.Test;
import org.springframework.context.support.GenericApplicationContext;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ManagedStartupTests {
    @Test
    void closesApplicationOnParentEof() throws IOException {
        try (var context = new GenericApplicationContext()) {
            context.refresh();
            WeblogWebApplication.awaitLauncher(new ByteArrayInputStream(new byte[] { 10 }), context);
            assertThat(context.isActive()).isFalse();
        }
    }

    @Test
    void brokenPipeAlsoClosesApplication() {
        try (var context = new GenericApplicationContext()) {
            context.refresh();
            InputStream broken = new InputStream() {
                @Override
                public int read() throws IOException {
                    throw new IOException("closed");
                }
            };
            assertThatThrownBy(() -> WeblogWebApplication.awaitLauncher(broken, context))
                    .isInstanceOf(IOException.class);
            assertThat(context.isActive()).isFalse();
        }
    }
}
