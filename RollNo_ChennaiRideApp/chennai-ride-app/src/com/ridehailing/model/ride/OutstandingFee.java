package com.ridehailing.model.ride;

import com.ridehailing.model.common.Money;
import com.ridehailing.model.user.Captain;

public record OutstandingFee(Captain captain, Money amount, CancellationReason reason) {}
