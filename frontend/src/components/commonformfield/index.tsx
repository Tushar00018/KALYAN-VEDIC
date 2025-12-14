import { FormKey } from '@pages/login';
import './CommonFormField.scss';
import { FormData } from 'src/typing/common';

interface CommonFormFieldProps {
    formData: Record<FormKey, FormData>;
    handleChange: (key: FormKey, value: string) => void;
}

const CommonFormField: React.FC<CommonFormFieldProps> = ({
    formData,
    handleChange,
}) => {

    const handleNumberChange = (key: FormKey, value: string) => {
        if (value === "") {
            handleChange(key, value);
            return;
        }

        if (!isNaN(Number(value))) {
            handleChange(key, value);
        }
    };

    return (
        <div className="common-form-field">
            {(Object.keys(formData) as FormKey[]).map((fieldKey) => {
                const {
                    key,
                    type,
                    value,
                    label,
                    isRequired,
                    error,
                    options,
                    maxLength
                } = formData[fieldKey];

                if (type === 'text') {
                    return (
                        <span key={key} className={`${key}-field ${error && 'field-error'} form-fields`}>
                            <label htmlFor={key} className="field-label">
                                {label}
                                {isRequired && <span className="required">*</span>}
                            </label>

                            <input
                                id={key}
                                value={value}
                                placeholder={label}
                                onChange={(e) =>
                                    handleChange(fieldKey, e.target.value)
                                }
                                aria-label={label}
                            />

                            {!!error && (
                                <span className="error-text">{error}</span>
                            )}
                        </span>
                    );
                }

                if (type === 'number') {
                    return (
                        <span key={key} className={`${key}-field ${error && 'field-error'} form-fields`}>
                            <label htmlFor={key} className="field-label">
                                {label}
                                {isRequired && <span className="required">*</span>}
                            </label>

                            <input
                                id={key}
                                value={value}
                                placeholder={label}
                                onChange={(e) => {
                                    const value = e.target.value;
                                    if (maxLength && value.length > maxLength) return;
                                    handleNumberChange(fieldKey, e.target.value)
                                }
                                }
                                aria-label={label}
                            />

                            {!!error && (
                                <span className="error-text">{error}</span>
                            )}
                        </span>
                    );
                }

                if (type === 'select') {
                    return (
                        <span key={key} className={`${key}-field ${error && 'field-error'} form-fields`}>
                            <label htmlFor={key} className="field-label">
                                {label}
                                {isRequired && <span className="required">*</span>}
                            </label>

                            <select
                                id={key}
                                value={value}
                                onChange={(e) =>
                                    handleChange(fieldKey, e.target.value)
                                }
                                required={isRequired}
                                aria-label={label}
                            >
                                <option value="" disabled>
                                    Select {label}
                                </option>

                                {options?.map((option) => (
                                    <option key={option} value={option}>
                                        {option}
                                    </option>
                                ))}
                            </select>

                            {!!error && (
                                <span className="error-text">{error}</span>
                            )}
                        </span>
                    );
                }

                return null;
            })}
        </div>
    );
};

export default CommonFormField;