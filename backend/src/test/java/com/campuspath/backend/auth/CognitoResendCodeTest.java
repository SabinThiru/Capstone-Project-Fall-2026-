package com.campuspath.backend.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;

import com.campuspath.backend.common.ApiException;

import software.amazon.awssdk.services.cognitoidentityprovider.CognitoIdentityProviderClient;
import software.amazon.awssdk.services.cognitoidentityprovider.model.ForgotPasswordRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.InvalidParameterException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.ResendConfirmationCodeRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.UserNotFoundException;

class CognitoResendCodeTest {

    private final CognitoIdentityProviderClient client = mock(CognitoIdentityProviderClient.class);
    private final CognitoAuthService service = new CognitoAuthService(client, "test-client-id", "test-secret");

    @Test
    void sendsANewCodeWithTheSecretHash() {
        service.resendConfirmationCode("test@my.unt.edu");

        ArgumentCaptor<ResendConfirmationCodeRequest> sent = ArgumentCaptor.forClass(ResendConfirmationCodeRequest.class);
        verify(client).resendConfirmationCode(sent.capture());
        assertThat(sent.getValue().username()).isEqualTo("test@my.unt.edu");
        assertThat(sent.getValue().clientId()).isEqualTo("test-client-id");
        assertThat(sent.getValue().secretHash()).isNotBlank();
    }

    @Test
    void alreadyVerifiedEmailIs400WithAClearMessage() {
        when(client.resendConfirmationCode(any(ResendConfirmationCodeRequest.class)))
                .thenThrow(InvalidParameterException.builder().message("User is already confirmed.").build());

        assertThatThrownBy(() -> service.resendConfirmationCode("test@my.unt.edu"))
                .isInstanceOf(ApiException.class)
                .hasMessage("This email is already verified. You can log in.")
                .satisfies(e -> assertThat(((ApiException) e).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void unknownEmailLooksTheSameAsSuccess() {
        when(client.resendConfirmationCode(any(ResendConfirmationCodeRequest.class)))
                .thenThrow(UserNotFoundException.builder().message("Username/client id combination not found.").build());

        assertThatCode(() -> service.resendConfirmationCode("nobody@my.unt.edu")).doesNotThrowAnyException();
    }

    @Test
    void forgotPasswordForUnknownEmailLooksTheSameAsSuccess() {
        when(client.forgotPassword(any(ForgotPasswordRequest.class)))
                .thenThrow(UserNotFoundException.builder().message("Username/client id combination not found.").build());

        assertThatCode(() -> service.forgotPassword("nobody@my.unt.edu")).doesNotThrowAnyException();
    }
}