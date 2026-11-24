function rellenarCredencialesDemo(correo, password) {
    const inputCorreo = document.getElementById('correo');
    const inputPass = document.getElementById('password');
    if (inputCorreo && inputPass) {
        inputCorreo.value = correo;
        inputPass.value = password;
        const form = inputCorreo.closest('form');
        if (form) {
            form.submit();
        }
    }
}

function imprimirDocumento() {
    window.print();
}

