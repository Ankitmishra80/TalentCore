/**
 * TalentCore Global JavaScript
 * Master Data dynamic lookups and UI interactions
 */

document.addEventListener('DOMContentLoaded', () => {
    console.log('TalentCore HRMS Application Initialized.');

    const companySelect = document.getElementById('companySelect');
    const departmentSelect = document.getElementById('departmentSelect');
    const designationSelect = document.getElementById('designationSelect');

    // Cascade: Company -> Departments
    if (companySelect && departmentSelect) {
        companySelect.addEventListener('change', async (e) => {
            const companyId = e.target.value;
            if (!companyId) return;

            try {
                const response = await fetch(`/api/v1/departments/by-company/${companyId}`);
                if (response.ok) {
                    const result = await response.json();
                    departmentSelect.innerHTML = '<option value="">-- Select Department --</option>';
                    if (result.data) {
                        result.data.forEach(d => {
                            const opt = document.createElement('option');
                            opt.value = d.id;
                            opt.textContent = d.departmentName;
                            departmentSelect.appendChild(opt);
                        });
                    }
                }
            } catch (err) {
                console.error('Failed to load departments', err);
            }
        });
    }

    // Cascade: Department -> Designations
    if (departmentSelect && designationSelect) {
        departmentSelect.addEventListener('change', async (e) => {
            const deptId = e.target.value;
            if (!deptId) return;

            try {
                const response = await fetch(`/api/v1/designations/by-department/${deptId}`);
                if (response.ok) {
                    const result = await response.json();
                    designationSelect.innerHTML = '<option value="">-- Select Designation --</option>';
                    if (result.data) {
                        result.data.forEach(d => {
                            const opt = document.createElement('option');
                            opt.value = d.id;
                            opt.textContent = d.name;
                            designationSelect.appendChild(opt);
                        });
                    }
                }
            } catch (err) {
                console.error('Failed to load designations', err);
            }
        });
    }

    // Quick Swipe Terminal in Attendance view
    const btnCheckIn = document.getElementById('btnCheckIn');
    const btnCheckOut = document.getElementById('btnCheckOut');
    const punchSelect = document.getElementById('punchEmployeeSelect');

    function getCsrfHeaders() {
        const headers = { 'Content-Type': 'application/json' };
        const tokenMeta = document.querySelector('meta[name="_csrf"]');
        const headerMeta = document.querySelector('meta[name="_csrf_header"]');
        if (tokenMeta && headerMeta) {
            headers[headerMeta.getAttribute('content')] = tokenMeta.getAttribute('content');
        }
        return headers;
    }

    if (btnCheckIn && punchSelect) {
        btnCheckIn.addEventListener('click', async () => {
            const employeeId = punchSelect.value;
            if (!employeeId) {
                alert('Please select an employee first.');
                return;
            }

            try {
                const response = await fetch('/api/v1/attendance/check-in', {
                    method: 'POST',
                    headers: getCsrfHeaders(),
                    body: JSON.stringify({ employeeId: Number(employeeId) })
                });
                const res = await response.json();
                if (response.ok) {
                    alert('Check-in recorded: ' + res.message);
                    window.location.reload();
                } else {
                    alert('Error: ' + (res.message || 'Check-in failed'));
                }
            } catch (err) {
                alert('Request failed: ' + err.message);
            }
        });
    }

    if (btnCheckOut && punchSelect) {
        btnCheckOut.addEventListener('click', async () => {
            const employeeId = punchSelect.value;
            if (!employeeId) {
                alert('Please select an employee first.');
                return;
            }

            try {
                const response = await fetch('/api/v1/attendance/check-out', {
                    method: 'POST',
                    headers: getCsrfHeaders(),
                    body: JSON.stringify({ employeeId: Number(employeeId) })
                });
                const res = await response.json();
                if (response.ok) {
                    alert('Check-out recorded: ' + res.message);
                    window.location.reload();
                } else {
                    alert('Error: ' + res.message);
                }
            } catch (err) {
                alert('Request failed');
            }
        });
    }
});
