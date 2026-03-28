package edu.uiuc.cs427app;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;

/**
 * Bound {@link Service} that exposes the {@link Authenticator} to the Android
 * AccountManager framework. When the system needs to interact with accounts of
 * type {@code edu.uiuc.cs427app}, it binds to this service and communicates
 * through the returned {@link IBinder}.
 */
public class AuthenticatorService extends Service {

    /** The authenticator instance that handles account operations. */
    private Authenticator authenticator;

    /**
     * Called when the service is first created.
     * Instantiates the {@link Authenticator} that will handle all
     * account-related requests from the AccountManager.
     */
    @Override
    public void onCreate() {
        authenticator = new Authenticator(this);
    }

    /**
     * Returns the {@link IBinder} for the {@link Authenticator}, allowing the
     * Android AccountManager framework to communicate with it.
     *
     * @param intent the Intent that was used to bind to this service
     * @return the communicator channel to the Authenticator
     */
    @Override
    public IBinder onBind(Intent intent) {
        return authenticator.getIBinder();
    }
}
