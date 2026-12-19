package com.anatero.kmp.connectivity

import kotlinx.coroutines.flow.Flow

/** The platform's network changes: the current state first, then each change, while collected. */
internal expect fun networkChanges(): Flow<Boolean>
