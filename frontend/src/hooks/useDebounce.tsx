import { useEffect, useState } from "react"

export const useDebounce = (value: any) => {
    const [debounceValue, setDebounceValue] = useState(value);

    useEffect(() => {
        const timer = setTimeout(() => setDebounceValue(value), 200);
        return () => clearTimeout(timer);
    }, [value])

    return debounceValue;
}