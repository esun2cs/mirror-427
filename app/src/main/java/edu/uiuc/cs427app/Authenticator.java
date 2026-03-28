package edu.uiuc.cs427app;

import android.accounts.*;
import android.content.Context;
import android.os.Bundle;

/**
 * Custom {@link AbstractAccountAuthenticator} for the weather app.
 * Provides stub implementations of all required authenticator methods.
 * The actual authentication logic (login/signup) is handled in
 * {@link LogInAuthActivity}; this class simply satisfies the Android
 * AccountManager framework contract.
 */
public class Authenticator extends AbstractAccountAuthenticator {

    /**
     * Constructs the Authenticator with the given application context.
     *
     * @param context the application context used by the superclass
     */
    public Authenticator(Context context) {
        super(context);
    }

    /**
     * Returns a Bundle that contains the Intent of the activity that can be
     * used to edit the properties. Not used in this app.
     *
     * @param response    the response to send the result back to the AccountManager
     * @param accountType the type of account to edit properties for
     * @return null (not implemented)
     */
    @Override public Bundle editProperties(AccountAuthenticatorResponse response, String accountType) { return null; }

    /**
     * Adds an account of the specified accountType. Not used directly;
     * account creation is handled by {@link LogInAuthActivity#signup()}.
     *
     * @param response         the response to send the result back to the AccountManager
     * @param accountType      the type of account to add
     * @param authTokenType    the type of auth token requested
     * @param requiredFeatures a String array of authenticator-specific features
     * @param options          a Bundle of authenticator-specific options
     * @return null (not implemented)
     */
    @Override public Bundle addAccount(AccountAuthenticatorResponse response, String accountType, String authTokenType, String[] requiredFeatures, Bundle options) { return null; }

    /**
     * Checks that the user knows the credentials of an account. Not used in this app.
     *
     * @param response the response to send the result back to the AccountManager
     * @param account  the account whose credentials are to be checked
     * @param options  a Bundle of authenticator-specific options
     * @return null (not implemented)
     */
    @Override public Bundle confirmCredentials(AccountAuthenticatorResponse response, Account account, Bundle options) { return null; }

    /**
     * Gets an authtoken for an account. Not used in this app.
     *
     * @param response      the response to send the result back to the AccountManager
     * @param account       the account whose auth token is requested
     * @param authTokenType the type of auth token requested
     * @param options       a Bundle of authenticator-specific options
     * @return null (not implemented)
     */
    @Override public Bundle getAuthToken(AccountAuthenticatorResponse response, Account account, String authTokenType, Bundle options) { return null; }

    /**
     * Returns a display label for the given auth token type. Not used in this app.
     *
     * @param authTokenType the type of auth token
     * @return null (not implemented)
     */
    @Override public String getAuthTokenLabel(String authTokenType) { return null; }

    /**
     * Updates the locally stored credentials for an account. Not used in this app.
     *
     * @param response      the response to send the result back to the AccountManager
     * @param account       the account whose credentials are to be updated
     * @param authTokenType the type of auth token to update
     * @param options       a Bundle of authenticator-specific options
     * @return null (not implemented)
     */
    @Override public Bundle updateCredentials(AccountAuthenticatorResponse response, Account account, String authTokenType, Bundle options) { return null; }

    /**
     * Checks if the account supports all the specified authenticator-specific features.
     * Not used in this app.
     *
     * @param response the response to send the result back to the AccountManager
     * @param account  the account to check
     * @param features an array of features to check
     * @return null (not implemented)
     */
    @Override public Bundle hasFeatures(AccountAuthenticatorResponse response, Account account, String[] features) { return null; }
}
