const API_URL = "http://localhost:8080";

// ===============================
// REGISTER
// ===============================

const registerForm = document.getElementById("registerForm");

if (registerForm) {

    registerForm.addEventListener("submit", async function (event) {

        event.preventDefault();

        const name = document.getElementById("name").value.trim();
        const email = document.getElementById("email").value.trim();
        const password = document.getElementById("password").value;
        const confirmPassword =
            document.getElementById("confirmPassword").value;

        const message = document.getElementById("registerMessage");

        // Check passwords
        if (password !== confirmPassword) {
            message.textContent = "Passwords do not match.";
            message.style.color = "red";
            return;
        }

        // Basic password validation
        if (password.length < 6) {
            message.textContent =
                "Password must contain at least 6 characters.";
            message.style.color = "red";
            return;
        }

        const user = {
            name: name,
            email: email,
            password: password
        };

        try {

            const response = await fetch(`${API_URL}/register`, {

                method: "POST",

                headers: {
                    "Content-Type": "application/json"
                },

                body: JSON.stringify(user)

            });

            const result = await response.json();

            if (result.success) {

                message.textContent =
                    "Registration successful! Redirecting to login...";

                message.style.color = "green";

                registerForm.reset();

                setTimeout(function () {
                    window.location.href = "index.html";
                }, 1500);

            } else {

                message.textContent = result.message;
                message.style.color = "red";

            }

        } catch (error) {

            console.error(error);

            message.textContent =
                "Cannot connect to the Java server. Make sure the server is running.";

            message.style.color = "red";
        }

    });
}


// ===============================
// LOGIN
// ===============================

const loginForm = document.getElementById("loginForm");

if (loginForm) {

    loginForm.addEventListener("submit", async function (event) {

        event.preventDefault();

        const email =
            document.getElementById("loginEmail").value.trim();

        const password =
            document.getElementById("loginPassword").value;

        const message =
            document.getElementById("loginMessage");

        const loginData = {
            email: email,
            password: password
        };

        try {

            const response = await fetch(`${API_URL}/login`, {

                method: "POST",

                headers: {
                    "Content-Type": "application/json"
                },

                body: JSON.stringify(loginData)

            });

            const result = await response.json();

            if (result.success) {

                message.textContent =
                    "Login successful! Welcome to Vicky Mart.";

                message.style.color = "green";

                // Store login information in browser localStorage
                localStorage.setItem(
                    "loggedInUser",
                    JSON.stringify(result.user)
                );

                // For now, show successful login
                setTimeout(function () {

                    alert(
                        "Welcome to Vicky Mart, " +
                        result.user.name + "!"
                    );

                }, 500);

            } else {

                message.textContent = result.message;
                message.style.color = "red";

            }

        } catch (error) {

            console.error(error);

            message.textContent =
                "Cannot connect to the Java server. Make sure the server is running.";

            message.style.color = "red";
        }

    });
}