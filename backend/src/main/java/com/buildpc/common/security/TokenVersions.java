package com.buildpc.common.security;

import java.util.OptionalInt;

public interface TokenVersions {

    OptionalInt current(long userId);
}
