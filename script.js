
const visitorForm = document.getElementById("visitorForm");

const purpose = document.getElementById("purpose");
const otherPurposeBox = document.getElementById("otherPurposeBox");
const otherPurpose = document.getElementById("otherPurpose");
const confidentialNote = document.getElementById("confidentialNote");

const formCard = document.getElementById("formCard");
const successCard = document.getElementById("successCard");
const newVisitorBtn = document.getElementById("newVisitorBtn");
const submitBtn = document.getElementById("submitBtn");

const visitDate = document.getElementById("visitDate");
const visitTime = document.getElementById("visitTime");

const visitorName = document.getElementById("visitorName");
const contact = document.getElementById("contact");
const designation = document.getElementById("designation");
const organization = document.getElementById("organization");
const place = document.getElementById("place");
const reference = document.getElementById("reference");

// Approved purpose options
const allowedPurposes = [
    "Official Discussion",
    "Admission Enquiry",
    "Academic Discussion",
    "Personal Meeting",
    "Business Meeting",
    "Confidential",
    "Other"
];

// Validation patterns
const namePattern =
    /^[\p{L}\p{M}][\p{L}\p{M} .'-]*$/u;

const designationPattern =
    /^(?=.*[\p{L}])[\p{L}\p{M} .,'()&\/-]+$/u;

const organizationPattern =
    /^(?=.*[\p{L}\p{N}])[\p{L}\p{M}\p{N} .,'()&\/-]+$/u;

const purposePattern =
    /^(?=.*[\p{L}\p{N}])[\p{L}\p{M}\p{N} .,'()&\/-]+$/u;

// Filter invalid characters while typing
function filterInput(field, invalidCharacters) {

    field.addEventListener("input", function () {

        this.value = this.value.replace(
            invalidCharacters,
            ""
        );

        this.setCustomValidity("");
    });
}

// Visitor name: letters and permitted punctuation
filterInput(
    visitorName,
    /[^\p{L}\p{M} .'-]/gu
);

// Contact: digits only, maximum 10 digits
contact.addEventListener("input", function () {

    this.value = this.value
        .replace(/\D/g, "")
        .slice(0, 10);

    this.setCustomValidity("");
});

// Designation
filterInput(
    designation,
    /[^\p{L}\p{M} .,'()&\/-]/gu
);

// Organization
filterInput(
    organization,
    /[^\p{L}\p{M}\p{N} .,'()&\/-]/gu
);

// Place
filterInput(
    place,
    /[^\p{L}\p{M}\p{N} .,'()&\/-]/gu
);

// Reference person
filterInput(
    reference,
    /[^\p{L}\p{M} .'-]/gu
);

// Other purpose
filterInput(
    otherPurpose,
    /[^\p{L}\p{M}\p{N} .,'()&\/-]/gu
);

// Automatically generate date and time
function updateDateTime() {

    const now = new Date();

    visitDate.value = now.toLocaleDateString("en-IN", {
        timeZone: "Asia/Kolkata",
        day: "2-digit",
        month: "long",
        year: "numeric"
    });

    visitTime.value = now.toLocaleTimeString("en-IN", {
        timeZone: "Asia/Kolkata",
        hour: "2-digit",
        minute: "2-digit",
        hour12: true
    });
}

updateDateTime();

// Display the correct purpose section
purpose.addEventListener("change", function () {

    otherPurposeBox.classList.add("hidden");
    confidentialNote.classList.add("hidden");

    otherPurpose.required = false;
    otherPurpose.setCustomValidity("");

    if (purpose.value === "Other") {

        otherPurposeBox.classList.remove("hidden");
        otherPurpose.required = true;

    } else if (purpose.value === "Confidential") {

        confidentialNote.classList.remove("hidden");
    }

    purpose.setCustomValidity("");
});

// Validate text fields
function validateTextField(
    field,
    pattern,
    message,
    minLength,
    maxLength
) {

    const value = field.value.trim();

    field.value = value;

    if (value.length === 0) {

        field.setCustomValidity(
            field.required ? "This field is required." : ""
        );

        return;
    }

    if (
        value.length < minLength ||
        value.length > maxLength
    ) {

        field.setCustomValidity(
            `Please enter between ${minLength} and ${maxLength} characters.`
        );

        return;
    }

    if (!pattern.test(value)) {

        field.setCustomValidity(message);
        return;
    }

    field.setCustomValidity("");
}

// Validate the complete registration form
function validateForm() {

    // Visitor name
    validateTextField(
        visitorName,
        namePattern,
        "Enter a valid name using letters, spaces, dots, hyphens or apostrophes.",
        2,
        100
    );

    // Contact number
    contact.value = contact.value.trim();

    if (!/^[6-9][0-9]{9}$/.test(contact.value)) {

        contact.setCustomValidity(
            "Enter a valid 10-digit Indian mobile number starting with 6, 7, 8 or 9."
        );

    } else {

        contact.setCustomValidity("");
    }

    // Designation
    validateTextField(
        designation,
        designationPattern,
        "Enter a valid designation.",
        2,
        100
    );

    // Organization
    validateTextField(
        organization,
        organizationPattern,
        "Enter a valid organization name.",
        2,
        150
    );

    // Purpose selection
    if (!allowedPurposes.includes(purpose.value)) {

        purpose.setCustomValidity(
            "Please select a valid purpose of visit."
        );

    } else {

        purpose.setCustomValidity("");
    }

    // Custom purpose
    if (purpose.value === "Other") {

        validateTextField(
            otherPurpose,
            purposePattern,
            "Enter a valid purpose description.",
            2,
            200
        );

    } else {

        otherPurpose.setCustomValidity("");
    }

    // Place
    validateTextField(
        place,
        organizationPattern,
        "Enter a valid city or place.",
        2,
        100
    );

    // Reference person: optional
    validateTextField(
        reference,
        namePattern,
        "Enter a valid reference person's name.",
        2,
        100
    );

    return visitorForm.reportValidity();
}

// Submit registration to Java backend
visitorForm.addEventListener("submit", async function (event) {

    event.preventDefault();

    if (!validateForm()) {
        return;
    }

    updateDateTime();

    // Registration data sent to Java backend
    const visitor = {

        visitorName: visitorName.value.trim(),

        contact: contact.value.trim(),

        designation: designation.value.trim(),

        organization: organization.value.trim(),

        purposeType: purpose.value,

        purpose: purpose.value === "Other"
            ? otherPurpose.value.trim()
            : purpose.value,

        place: place.value.trim(),

        reference: reference.value.trim()
    };

    submitBtn.disabled = true;

    try {

        const response = await fetch("/api/visitors", {

            method: "POST",

            headers: {
                "Content-Type": "application/json"
            },

            body: JSON.stringify(visitor)
        });

        const result = await response.json();

        if (!response.ok || !result.success) {

            alert(
                result.message ||
                "Registration failed. Please try again."
            );

            return;
        }

        formCard.classList.add("hidden");

        successCard.classList.remove("hidden");

        successCard.scrollIntoView({
            behavior: "smooth",
            block: "center"
        });

    } catch (error) {

        console.error("Registration error:", error);

        alert(
            "Unable to connect to the server. Please check whether the Java server is running."
        );

    } finally {

        submitBtn.disabled = false;
    }
});

// Register another visitor
newVisitorBtn.addEventListener("click", function () {

    visitorForm.reset();

    otherPurposeBox.classList.add("hidden");

    confidentialNote.classList.add("hidden");

    otherPurpose.required = false;

    // Clear old validation messages
    visitorForm.querySelectorAll(
        "input, select"
    ).forEach(function (field) {

        field.setCustomValidity("");
    });

    updateDateTime();

    successCard.classList.add("hidden");

    formCard.classList.remove("hidden");

    formCard.scrollIntoView({
        behavior: "smooth",
        block: "start"
    });
});
