package com.teatro.sicuro.biglietteria.config;

import javax.sql.DataSource;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Logger;

public class SwappableDataSource implements DataSource {

    private final AtomicReference<DataSource> delegate = new AtomicReference<>();

    public void setDelegate(DataSource newDelegate) {
        if (newDelegate == null) throw new IllegalArgumentException("delegate cannot be null");
        delegate.set(newDelegate);
    }

    private DataSource d() {
        DataSource ds = delegate.get();
        if (ds == null) throw new IllegalStateException("DataSource delegate not initialized yet");
        return ds;
    }

    @Override public Connection getConnection() throws SQLException { return d().getConnection(); }
    @Override public Connection getConnection(String username, String password) throws SQLException { return d().getConnection(username, password); }

    @Override public <T> T unwrap(Class<T> iface) throws SQLException { return d().unwrap(iface); }
    @Override public boolean isWrapperFor(Class<?> iface) throws SQLException { return d().isWrapperFor(iface); }

    @Override public PrintWriter getLogWriter() throws SQLException { return d().getLogWriter(); }
    @Override public void setLogWriter(PrintWriter out) throws SQLException { d().setLogWriter(out); }

    @Override public void setLoginTimeout(int seconds) throws SQLException { d().setLoginTimeout(seconds); }
    @Override public int getLoginTimeout() throws SQLException { return d().getLoginTimeout(); }

    @Override public Logger getParentLogger() {
        try { return d().getParentLogger(); }
        catch (Exception e) { throw new RuntimeException(e); }
    }
}
