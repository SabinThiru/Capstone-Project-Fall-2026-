
const API_BASE_URL = "http://127.0.0.1:8080";

const requestView = document.getElementById("requestView");
const sentView = document.getElementById("sentView");
const successView = document.getElementById("successView");

const forgotForm = document.getElementById("forgotForm");
const forgotEmail = document.getElementById("forgotEmail");
const forgotEmailField = document.getElementById("forgotEmailField");
const forgotEmailError = document.getElementById("forgotEmailError");

const sendResetBtn = document.getElementById("sendResetBtn");
const sendResetLabel = sendResetBtn.querySelector(".btn-label");

const sentEmail = document.getElementById("sentEmail");
const resendBtn = document.getElementById("resendBtn");
const changeEmailBtn = document.getElementById("changeEmailBtn");

const resetForm = document.getElementById("resetForm");
const resetCode = document.getElementById("resetCode");
const newPassword = document.getElementById("newPassword");
const confirmNewPassword = document.getElementById("confirmNewPassword");
const resetError = document.getElementById("resetError");
const resetPasswordBtn = document.getElementById("resetPasswordBtn");

const RESEND_SECONDS = 30;
const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

let resendTimer = null;
let recoveryEmail = "";

// Request verification code from AWS Cognito
async function requestPasswordReset(email) {
  const response = await fetch(
      `${API_BASE_URL}/api/auth/forgot-password`,
      {
        method: "POST",
        headers: {
          "Content-Type": "application/json"
        },
        body: JSON.stringify({ email })
      }
  );

  if (!response.ok) {
    throw new Error("Unable to request a verification code.");
  }
}

// Reset password using the verification code
async function resetPassword(email, confirmationCode, newPassword) {
  const response = await fetch(
      `${API_BASE_URL}/api/auth/reset-password`,
      {
        method: "POST",
        headers: {
          "Content-Type": "application/json"
        },
        body: JSON.stringify({
          email,
          confirmationCode,
          newPassword
        })
      }
  );

  if (!response.ok) {
    throw new Error(
        "Password reset failed. Check your code and password requirements."
    );
  }
}

// Switch between the three views
function showView(name) {
  requestView.hidden = name !== "request";
  sentView.hidden = name !== "sent";
  successView.hidden = name !== "success";

  const titles = {
    request: "Forgot password | CampusPath",
    sent: "Reset password | CampusPath",
    success: "Password reset successful | CampusPath"
  };

  document.title = titles[name];
}

// Display email validation errors
function setError(message) {
  forgotEmailError.textContent = message;

  forgotEmailField.classList.toggle(
      "has-error",
      Boolean(message)
  );

  forgotEmail.setAttribute(
      "aria-invalid",
      message ? "true" : "false"
  );
}

// Validate email address
function validateEmail() {
  const value = forgotEmail.value.trim();

  if (!value) {
    setError("Please enter your email address.");
    return false;
  }

  if (!EMAIL_PATTERN.test(value)) {
    setError("Please enter a valid email address.");
    return false;
  }

  setError("");
  return true;
}

// Update request button
function setSending(sending) {
  sendResetBtn.disabled = sending;

  sendResetLabel.textContent = sending
      ? "Sending..."
      : "Send verification code";
}

// Resend verification code cooldown
function startResendCooldown() {
  clearInterval(resendTimer);

  let remaining = RESEND_SECONDS;

  resendBtn.disabled = true;
  resendBtn.textContent = `Resend in ${remaining}s`;

  resendTimer = setInterval(() => {
    remaining--;

    if (remaining <= 0) {
      clearInterval(resendTimer);

      resendBtn.disabled = false;
      resendBtn.textContent = "Resend the code";
    } else {
      resendBtn.textContent = `Resend in ${remaining}s`;
    }
  }, 1000);
}

// Clear email error while typing
forgotEmail.addEventListener("input", () => {
  setError("");
});

// Step 1: Request verification code
forgotForm.addEventListener("submit", async (event) => {
  event.preventDefault();

  if (!validateEmail()) {
    forgotEmail.focus();
    return;
  }

  const email = forgotEmail.value.trim();

  setSending(true);

  try {
    await requestPasswordReset(email);

    recoveryEmail = email;
    sentEmail.textContent = email;

    resetForm.reset();
    resetError.textContent = "";

    showView("sent");
    startResendCooldown();

    resetCode.focus();

  } catch (error) {
    setError(
        error instanceof TypeError
            ? "Cannot reach the backend."
            : error.message
    );
  } finally {
    setSending(false);
  }
});

// Step 2: Verify code and reset password
resetForm.addEventListener("submit", async (event) => {
  event.preventDefault();

  resetError.textContent = "";

  const code = resetCode.value.trim();
  const password = newPassword.value;
  const confirmation = confirmNewPassword.value;

  if (!/^\d{6}$/.test(code)) {
    resetError.textContent =
        "Please enter a valid 6-digit verification code.";
    return;
  }

  // Cognito password requirements
  const validPassword =
      password.length >= 8 &&
      /[A-Z]/.test(password) &&
      /[a-z]/.test(password) &&
      /[0-9]/.test(password) &&
      /[^A-Za-z0-9\s]/.test(password);

  if (!validPassword) {
    resetError.textContent =
        "Password must contain at least 8 characters, uppercase, lowercase, a number, and a special character.";
    return;
  }

  if (password !== confirmation) {
    resetError.textContent = "Passwords do not match.";
    return;
  }

  resetPasswordBtn.disabled = true;
  resendBtn.disabled = true;
  changeEmailBtn.disabled = true;
  clearInterval(resendTimer);

  resetPasswordBtn.textContent = "Resetting password...";

  try {
    await resetPassword(
        recoveryEmail,
        code,
        password
    );

    resetForm.reset();
    recoveryEmail = "";

    showView("success");

  } catch (error) {
    resetError.textContent =
        error instanceof TypeError
            ? "Cannot reach the backend."
            : error.message;

    startResendCooldown();

  } finally {
    resetPasswordBtn.disabled = false;
    changeEmailBtn.disabled = false;
    resetPasswordBtn.textContent = "Reset password";
  }
});

// Resend verification code
resendBtn.addEventListener("click", async () => {
  if (resendBtn.disabled || !recoveryEmail) return;

  resendBtn.disabled = true;
  resetPasswordBtn.disabled = true;
  changeEmailBtn.disabled = true;

  resendBtn.textContent = "Sending...";
  resetError.textContent = "";

  try {
    await requestPasswordReset(recoveryEmail);
    resetCode.value = "";

  } catch (error) {
    resetError.textContent =
        "Unable to resend the code. Please try again.";

  } finally {
    resetPasswordBtn.disabled = false;
    changeEmailBtn.disabled = false;
    startResendCooldown();
  }
});

// Use a different email address
changeEmailBtn.addEventListener("click", () => {
  clearInterval(resendTimer);

  recoveryEmail = "";
  resetForm.reset();
  resetError.textContent = "";

  showView("request");

  forgotEmail.focus();
  forgotEmail.select();
});

// Prefill email if provided in the URL
const prefill = new URLSearchParams(
    window.location.search
).get("email");

if (prefill) {
  forgotEmail.value = prefill;
}

showView("request");
