package com.buildpc.common.security;

import java.util.OptionalInt;

/** Implemented by the module that owns accounts, so that this package does not depend on it. */
public interface TokenVersions {

    /** Lowest version still accepted in the user's access tokens; empty when the user does not exist. */
    OptionalInt current(long userId);
}
