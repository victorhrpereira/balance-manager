package com.example.balancemanager.common

import java.util.UUID

class ClientNotFoundException(clientId: UUID) :
    RuntimeException("Client $clientId was not found")

class InactiveClientException(clientId: UUID) :
    RuntimeException("Client $clientId is inactive and cannot receive operations")

class InvalidOperationAmountException :
    RuntimeException("Operation amount must not be zero")
