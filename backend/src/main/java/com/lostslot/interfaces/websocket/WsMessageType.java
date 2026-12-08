package com.lostslot.interfaces.websocket;

public enum WsMessageType {
    // Client -> Server
    SESSION_INIT,
    SPIN,
    SET_BET,
    DEPOSIT,
    GET_PAYTABLE,
    GET_RTP,
    GET_STATE,
    PING,

    // Server -> Client
    SESSION_STATE,
    SPIN_RESULT,
    PAYTABLE,
    RTP_SPEC,
    JACKPOT_UPDATE,
    BIG_WIN_BROADCAST,
    PONG,
    ERROR
}
